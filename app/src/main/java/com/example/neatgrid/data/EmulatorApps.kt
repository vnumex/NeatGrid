package com.example.neatgrid.data

object EmulatorApps {
    fun isEmulatorOrFrontend(packageName: String, label: String = ""): Boolean {
        return GameToolFilter.isExcluded(packageName, label)
    }
}
