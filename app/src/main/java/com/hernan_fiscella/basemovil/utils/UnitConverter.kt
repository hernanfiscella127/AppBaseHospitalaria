package com.hernan.fiscela.basemovil.utils

object UnitConverter {

    private const val METERS_TO_FEET = 3.28084
    private const val FEET_TO_METERS = 0.3048


    fun metersToFeet(meters: Int): Int {
        return (meters * METERS_TO_FEET).toInt()
    }

    fun feetToMeters(feet: Int): Int {
        return (feet * FEET_TO_METERS).toInt()
    }


    fun formatDistance(distanceInMeters: Int, unit: String): Pair<Int, String> {
        return when (unit) {
            "pies" -> Pair(metersToFeet(distanceInMeters), "ft")
            else -> Pair(distanceInMeters, "m")
        }
    }

    fun toMeters(value: Int, unit: String): Int {
        return when (unit) {
            "pies" -> feetToMeters(value)
            else -> value
        }
    }
}