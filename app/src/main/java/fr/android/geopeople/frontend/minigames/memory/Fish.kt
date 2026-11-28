package fr.android.geopeople.frontend.minigames.memory

import android.content.Context
import kotlin.collections.map
import kotlin.text.substringBeforeLast

data class Fish(val filename:String) {
    val fish:String get() =filename.substringBeforeLast(".");

    companion object{
        fun loadFishes(context: Context): List<Fish>{
            return context.assets.list("fishes")?.map { Fish(it) }?: emptyList()
        }
    }

}