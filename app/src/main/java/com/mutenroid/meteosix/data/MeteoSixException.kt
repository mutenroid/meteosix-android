package com.mutenroid.meteosix.data

class MeteoSixException(
    val code: String,
    message: String,
) : Exception(message)
