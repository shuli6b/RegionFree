package io.github.shuli6b.regionfree

import android.app.Application
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import java.util.concurrent.CopyOnWriteArrayList

class RegionFreeApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        XposedServiceHolder.init()
    }
}

object XposedServiceHolder {

    @Volatile
    var service: XposedService? = null
        private set

    private var initialized = false
    private val listeners = CopyOnWriteArrayList<(XposedService?) -> Unit>()

    @Synchronized
    fun init() {
        if (initialized) return
        initialized = true
        try {
            XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
                override fun onServiceBind(svc: XposedService) {
                    service = svc
                    listeners.forEach { it(svc) }
                }

                override fun onServiceDied(svc: XposedService) {
                    if (service == svc) {
                        service = null
                        listeners.forEach { it(null) }
                    }
                }
            })
        } catch (_: Throwable) {
        }
    }

    fun addListener(listener: (XposedService?) -> Unit) {
        listeners.add(listener)
        service?.let { listener(it) }
    }

    fun removeListener(listener: (XposedService?) -> Unit) {
        listeners.remove(listener)
    }
}
