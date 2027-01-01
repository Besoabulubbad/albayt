package app.albayt.core.ui

import app.albayt.core.designsystem.component.MoonTurn
import app.albayt.core.model.MoonStand

/** The moon's lean as the design system draws it. */
fun MoonStand.turn(): MoonTurn = MoonTurn(north = north.toFloat(), light = light.toFloat())
