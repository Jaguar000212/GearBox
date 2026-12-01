package com.jaguar.gearbox.data

import com.jaguar.gearbox.R

/** Secondary browse filters. They never change the tool's home category or take action. */
enum class ToolTaskTag(val label: Int, val routes: Set<String>) {
    CONVERT(
        R.string.discovery_convert, setOf(
            Tools.ROUTE_UNIT_CONVERTER,
            Tools.ROUTE_BASE_CONVERTER,
            Tools.ROUTE_TIME_ZONE_CONVERTER,
            Tools.ROUTE_DECIMAL_TO_FRACTION,
            Tools.ROUTE_NUMBER_TO_WORDS,
            Tools.ROUTE_NUMBER_TO_ROMAN,
            Tools.ROUTE_MORSE_BINARY,
            Tools.ROUTE_COLOR_PICKER
        )
    ),
    IMAGES_COLOR(
        R.string.discovery_images, setOf(
            Tools.ROUTE_IMAGE_STUDIO, Tools.ROUTE_ASPECT_RATIO,
            Tools.ROUTE_COLOR_PICKER, Tools.ROUTE_COLOR_BLEND, Tools.ROUTE_MAGNIFIER
        )
    ),
    COMPARE_DECIDE(
        R.string.discovery_compare, setOf(
            Tools.ROUTE_TEXT_DIFF,
            Tools.ROUTE_DECISION_MATRIX,
            Tools.ROUTE_ONE_OF_TWO,
            Tools.ROUTE_FLIP_COIN,
            Tools.ROUTE_RANDOM,
            Tools.ROUTE_TEAM_PICKER
        )
    ),
    PLAY_SCORE(
        R.string.discovery_play, setOf(
            Tools.ROUTE_SCOREBOARD, Tools.ROUTE_CHESS_SCOREBOARD,
            Tools.ROUTE_DICE, Tools.ROUTE_TAMBOLA, Tools.ROUTE_RPS, Tools.ROUTE_TIC_TAC_TOE,
            Tools.ROUTE_SPIN_BOTTLE, Tools.ROUTE_FLIP_COIN
        )
    ),
    CAMERA_SENSORS(
        R.string.discovery_sensors, setOf(
            Tools.ROUTE_BARCODE_SCANNER,
            Tools.ROUTE_MAGNIFIER,
            Tools.ROUTE_BUBBLE_LEVEL,
            Tools.ROUTE_COMPASS,
            Tools.ROUTE_SENSOR_CHECKER,
            Tools.ROUTE_PROXIMITY,
            Tools.ROUTE_BAROMETER,
            Tools.ROUTE_SOUND_METER,
            Tools.ROUTE_LIGHT_METER,
            Tools.ROUTE_PITCH_TUNER
        )
    ),
}
