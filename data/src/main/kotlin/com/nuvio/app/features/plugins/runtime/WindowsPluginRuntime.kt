package com.nuvio.app.features.plugins.runtime

import com.dokar.quickjs.QuickJs
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

val pluginDispatcher: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1)

fun QuickJs.configurePluginRuntime() = Unit
