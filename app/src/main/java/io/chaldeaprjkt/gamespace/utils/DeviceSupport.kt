/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package io.chaldeaprjkt.gamespace.utils

import android.content.Context
import android.os.Build
import android.os.SystemProperties
import android.os.Vibrator

val isBypassChargeSupported
    get() = Build.MANUFACTURER.equals("Google", ignoreCase = true) ||
        SystemProperties.getBoolean("persist.sys.battery_bypass_supported", false)

val Context.hasVibrator
    get() = getSystemService(Vibrator::class.java)?.hasVibrator() == true
