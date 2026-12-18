#pragma once

// Included inside the bridge namespace after MpvApi. Only the map and byte-array
// portions of libmpv's client ABI are needed for screenshot-raw.
class SeekPreview {
    struct Node;
    struct List { int count; Node *values; char **keys; };
    struct Bytes { void *data; size_t size; };
    struct Node {
        union { int64_t number; List *map; Bytes *bytes; char *text; };
        mpv_format format;
    };
    using Deliver = std::function<void(std::wstring)>;
    struct Queue {
        std::mutex mutex;
        std::condition_variable changed;
        int64_t pending = -1;
        std::atomic_bool stopped{false};
    };
    std::shared_ptr<Queue> queue = std::make_shared<Queue>();
    std::thread worker;

    static std::wstring capture(MpvApi &api, mpv_handle *handle) {
        using Command = int (*)(mpv_handle *, const char **, Node *);
        using Free = void (*)(Node *);
        static auto command = reinterpret_cast<Command>(GetProcAddress(api.library, "mpv_command_ret"));
        static auto release = reinterpret_cast<Free>(GetProcAddress(api.library, "mpv_free_node_contents"));
        const char *args[] = {"screenshot-raw", "video", "rgba", nullptr};
        Node result{};
        if (!command || !release || command(handle, args, &result) < 0) return {};
        std::unique_ptr<Node, Free> cleanup(&result, release);
        if (result.format != MPV_FORMAT_NODE_MAP) return {};
        auto map = result.map;
        Bytes *pixels = nullptr;
        int64_t width = 0, height = 0, stride = 0;
        for (int i = 0; i < map->count; i++) {
            const std::string key = map->keys[i];
            auto &item = map->values[i];
            if (item.format == MPV_FORMAT_BYTE_ARRAY && key == "data") pixels = item.bytes;
            if (item.format != MPV_FORMAT_INT64) continue;
            if (key == "w") width = item.number;
            if (key == "h") height = item.number;
            if (key == "stride") stride = item.number;
        }
        if (!pixels || width != 224 || height != 126 || stride != 896 || pixels->size < 896 * 126) return {};
        DWORD length = 4 * (896 * 126 / 3) + 1;
        std::wstring encoded(length, 0);
        if (!CryptBinaryToStringW(static_cast<BYTE *>(pixels->data), 896 * 126,
                CRYPT_STRING_BASE64 | CRYPT_STRING_NOCRLF, encoded.data(), &length)) return {};
        encoded.resize(length);
        return encoded;
    }

    using Decoder = std::unique_ptr<mpv_handle, MpvApi::mpv_terminate_destroy_fn>;

    static std::wstring decode(MpvApi &api, Decoder &decoder, const std::shared_ptr<Queue> &q,
                               const std::string &url, const std::string &fields, int64_t target) {
        auto seconds = std::to_string(target / 1000.0);
        if (!decoder) {
            decoder.reset(api.create());
            if (!decoder) return {};
            auto option = [&](const char *key, const char *value) {
                return api.setOptionString(decoder.get(), key, value) >= 0;
            };
            if (!option("config", "no") || !option("vo", "null") || !option("audio", "no") ||
                !option("pause", "yes") || !option("sub", "no") || !option("vf", "scale=224:126") ||
                !option("start", seconds.c_str())) return {};
            option("vd-lavc-threads", "2");
            option("network-timeout", "8");
            option("demuxer-max-bytes", "16MiB");
            option("demuxer-readahead-secs", "1");
            option("autoload-files", "no");
            if (!fields.empty() && !option("http-header-fields", fields.c_str())) return {};
            if (api.initialize(decoder.get()) < 0) return {};
            const char *load[] = {"loadfile", url.c_str(), nullptr};
            if (api.command(decoder.get(), load) < 0) return {};
        } else {
            const char *seek[] = {"seek", seconds.c_str(), "absolute+exact", nullptr};
            if (api.command(decoder.get(), seek) < 0) return {};
        }
        const auto deadline = std::chrono::steady_clock::now() + std::chrono::seconds(10);
        while (!q->stopped) {
            auto event = api.waitEvent(decoder.get(), .1);
            if (event->event_id == MPV_EVENT_END_FILE || event->event_id == MPV_EVENT_SHUTDOWN ||
                std::chrono::steady_clock::now() > deadline) return {};
            if (event->event_id != MPV_EVENT_PLAYBACK_RESTART) continue;
            return capture(api, decoder.get());
        }
        return {};
    }

    static void run(std::shared_ptr<Queue> q, std::string url, std::string fields, Deliver deliver) {
        auto &api = mpvApi();
        Decoder decoder(nullptr, api.terminateDestroy);
        while (!q->stopped) {
            std::unique_lock lock(q->mutex);
            if (!q->changed.wait_for(lock, std::chrono::seconds(8), [&] { return q->stopped || q->pending >= 0; })) {
                lock.unlock();
                decoder.reset(); // Release the extra connection when the pointer leaves.
                continue;
            }
            if (q->stopped) break;
            const auto target = q->pending;
            q->pending = -1;
            lock.unlock();
            // A transient HTTP error, end-of-file or timeout invalidates this decoder,
            // not the worker. Retry once unless a newer hover supersedes this target.
            for (int attempt = 0; attempt < 2 && !q->stopped; ++attempt) {
                auto frame = decode(api, decoder, q, url, fields, target);
                if (!frame.empty()) {
                    if (!q->stopped) deliver(L"window.seekPreviewFrame?.(" + std::to_wstring(target) + L",'" + frame + L"')");
                    break;
                }
                decoder.reset();
                std::unique_lock wait(q->mutex);
                if (q->changed.wait_for(wait, std::chrono::milliseconds(350),
                        [&] { return q->stopped || q->pending >= 0; })) break;
            }
        }
    }

public:
    std::string source, headers;

    void request(int64_t ms, Deliver deliver) {
        std::lock_guard lock(queue->mutex);
        if (queue->stopped || source.empty()) return;
        queue->pending = ms; // Coalesce pointer movement into the latest target.
        if (!worker.joinable()) {
            worker = std::thread([q = queue, url = source, fields = headers, deliver = std::move(deliver)] {
                try { run(q, url, fields, deliver); } catch (...) { /* Preview failure must not affect playback. */ }
            });
        }
        queue->changed.notify_one();
    }

    void stop() {
        std::lock_guard lock(queue->mutex);
        queue->stopped = true;
        queue->changed.notify_one();
    }

    std::thread &thread() { return worker; }
};
