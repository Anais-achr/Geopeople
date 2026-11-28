package com.geopeople.init

import org.springframework.stereotype.Component

@Component
class SeedState {
    @Volatile
    var seedExecute: Boolean = false
}