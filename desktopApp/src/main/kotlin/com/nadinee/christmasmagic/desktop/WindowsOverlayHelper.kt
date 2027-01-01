package com.nadinee.christmasmagic.desktop

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.platform.win32.WinUser
import java.awt.MouseInfo
import java.awt.Window
import com.sun.jna.platform.win32.WinDef.RECT

data class CursorPoint(val x: Float, val y: Float)

data class ForegroundWindowTop(val leftDp: Float, val rightDp: Float, val topDp: Float)

object WindowsOverlayHelper {
    private var lastClickThrough: Boolean? = null

    fun setClickThrough(awtWindow: Window, clickThrough: Boolean) {
        if (lastClickThrough == clickThrough) return
        try {
            val pointer: Pointer? = Native.getComponentPointer(awtWindow)
            if (pointer == null || Pointer.nativeValue(pointer) == 0L) return
            val hwnd = HWND(pointer)
            val exStyle = User32.INSTANCE.GetWindowLong(hwnd, WinUser.GWL_EXSTYLE)
            val newStyle = if (clickThrough) {
                exStyle or WinUser.WS_EX_LAYERED or WinUser.WS_EX_TRANSPARENT
            } else {
                (exStyle or WinUser.WS_EX_LAYERED) and WinUser.WS_EX_TRANSPARENT.inv()
            }
            User32.INSTANCE.SetWindowLong(hwnd, WinUser.GWL_EXSTYLE, newStyle)
            lastClickThrough = clickThrough
        } catch (_: Throwable) {
        }
    }

    fun getCursorInWindow(awtWindow: Window): CursorPoint? {
        if (!awtWindow.isShowing) return null
        return try {
            val p = MouseInfo.getPointerInfo()?.location ?: return null
            val loc = awtWindow.locationOnScreen
            CursorPoint((p.x - loc.x).toFloat(), (p.y - loc.y).toFloat())
        } catch (_: Throwable) {
            null
        }
    }

    fun isForegroundAppWindow(awtWindow: Window): Boolean {
        return try {
            val fg = User32.INSTANCE.GetForegroundWindow() ?: return false
            if (!User32.INSTANCE.IsWindowVisible(fg)) return false

            val ourPtr = Native.getComponentPointer(awtWindow)
            if (ourPtr != null && fg.pointer != null &&
                Pointer.nativeValue(fg.pointer) == Pointer.nativeValue(ourPtr)
            ) {
                return false
            }

            val classBuf = CharArray(128)
            val len = User32.INSTANCE.GetClassName(fg, classBuf, classBuf.size)
            val className = if (len > 0) String(classBuf, 0, len) else ""
            if (className == "Progman" ||
                className == "WorkerW" ||
                className == "Shell_TrayWnd" ||
                className == "Shell_SecondaryTrayWnd"
            ) {
                return false
            }

            val rect = RECT()
            if (!User32.INSTANCE.GetWindowRect(fg, rect)) return false
            if (rect.left <= -10000 || rect.top <= -10000) return false
            val w = rect.right - rect.left
            val h = rect.bottom - rect.top
            w > 120 && h > 120
        } catch (_: Throwable) {
            false
        }
    }

    private const val VK_CONTROL = 0x11
    private const val VK_SHIFT = 0x10
    private const val VK_H = 0x48
    private var lastHotkeyDown = false

    fun pollHideHotkeyPressed(): Boolean {
        return try {
            val ctrl = (User32.INSTANCE.GetAsyncKeyState(VK_CONTROL).toInt() and 0x8000) != 0
            val shift = (User32.INSTANCE.GetAsyncKeyState(VK_SHIFT).toInt() and 0x8000) != 0
            val h = (User32.INSTANCE.GetAsyncKeyState(VK_H).toInt() and 0x8000) != 0
            val down = ctrl && shift && h
            val triggered = down && !lastHotkeyDown
            lastHotkeyDown = down
            triggered
        } catch (_: Throwable) {
            false
        }
    }

    fun getForegroundWindowTop(awtWindow: Window, density: Float): ForegroundWindowTop? {
        if (!awtWindow.isShowing) return null
        return try {
            val fg = User32.INSTANCE.GetForegroundWindow() ?: return null
            if (!User32.INSTANCE.IsWindowVisible(fg)) return null

            val ourPtr = Native.getComponentPointer(awtWindow)
            if (ourPtr != null && fg.pointer != null &&
                Pointer.nativeValue(fg.pointer) == Pointer.nativeValue(ourPtr)
            ) {
                return null
            }

            val classBuf = CharArray(128)
            val len = User32.INSTANCE.GetClassName(fg, classBuf, classBuf.size)
            val className = if (len > 0) String(classBuf, 0, len) else ""
            if (className == "Progman" ||
                className == "WorkerW" ||
                className == "Shell_TrayWnd" ||
                className == "Shell_SecondaryTrayWnd"
            ) {
                return null
            }

            val rect = RECT()
            if (!User32.INSTANCE.GetWindowRect(fg, rect)) return null
            if (rect.left <= -10000 || rect.top <= -10000) return null
            val w = rect.right - rect.left
            val h = rect.bottom - rect.top
            if (w < 260 || h < 120) return null

            val loc = awtWindow.locationOnScreen
            val safeDensity = density.coerceAtLeast(0.5f)
            ForegroundWindowTop(
                leftDp = (rect.left - loc.x) / safeDensity,
                rightDp = (rect.right - loc.x) / safeDensity,
                topDp = (rect.top - loc.y) / safeDensity
            )
        } catch (_: Throwable) {
            null
        }
    }
}
