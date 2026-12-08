package com.github.damontecres.stashapp.views

object DurationPicker2 {
    fun getHours(value: Long) = (value / (3600 * 1000)).toInt()

    fun getMinutes(value: Long) = ((value % (3600 * 1000)) / (60 * 1000)).toInt()

    fun getSeconds(value: Long) = (value % (60 * 1000) / 1000).toInt()

    fun getMilliseconds(value: Long) = (value % 1000).toInt()
}
