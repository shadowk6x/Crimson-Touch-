package com.crimson.touch.media.manga.reader

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs

/** Intercepts a chapter-edge pull before the page view consumes the gesture. */
class ChapterOverscrollLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    var verticalPages: Boolean = true
    var pullEnabled: () -> Boolean = { false }
    var canStartPull: (Float, Float) -> Boolean = { _, _ -> true }
    var onPullStart: () -> Unit = {}
    var onPullChanged: (edge: Int, distancePx: Float) -> Unit = { _, _ -> }
    var onPullReleased: (edge: Int, distancePx: Float) -> Unit = { _, _ -> }
    var onPullCancelled: () -> Unit = {}

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var tracking = false
    private var captured = false
    private var activePointerId = INVALID_POINTER
    private var downCoordinate = 0f
    private var lastCoordinate = 0f
    private var pullEdge = 0
    private var pullDistancePx = 0f
    private var lastEventTime = Long.MIN_VALUE

    companion object {
        private const val INVALID_POINTER = -1
    }

    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        // Keep observing the child drag while the option is enabled. The zoom guard
        // still lets the page image own gestures when it is enlarged.
        if (disallowIntercept && pullEnabled()) {
            parent?.requestDisallowInterceptTouchEvent(true)
            return
        }
        super.requestDisallowInterceptTouchEvent(disallowIntercept)
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                resetGesture()
                if (!pullEnabled()) return false
                tracking = true
                activePointerId = event.getPointerId(0)
                downCoordinate = coordinate(event, 0)
                lastCoordinate = downCoordinate
                onPullStart()
                return false
            }

            MotionEvent.ACTION_MOVE -> {
                if (captured) return true
                if (!tracking || !pullEnabled()) {
                    resetGesture()
                    return false
                }
                val pointerIndex = event.findPointerIndex(activePointerId)
                if (pointerIndex < 0 || event.pointerCount != 1) {
                    resetGesture()
                    return false
                }
                val current = coordinate(event, pointerIndex)
                val delta = current - lastCoordinate
                lastCoordinate = current
                if (abs(current - downCoordinate) < touchSlop || abs(delta) < 1f) return false

                val edge = if (delta > 0f) -1 else 1
                val recycler = getChildAt(0) as? RecyclerView ?: return false
                val canScrollTowardEdge = if (verticalPages) {
                    recycler.canScrollVertically(edge)
                } else {
                    recycler.canScrollHorizontally(edge)
                }
                if (canScrollTowardEdge || !canStartPull(event.getX(pointerIndex), event.getY(pointerIndex))) {
                    return false
                }

                captured = true
                pullEdge = edge
                pullDistancePx = abs(delta)
                lastEventTime = event.eventTime
                parent?.requestDisallowInterceptTouchEvent(true)
                onPullChanged(pullEdge, pullDistancePx)
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN,
            MotionEvent.ACTION_POINTER_UP -> {
                if (captured) return true
                resetGesture()
                return false
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                if (captured) return true
                resetGesture()
                return false
            }
        }
        return captured
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!captured) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (event.eventTime == lastEventTime) return true
                lastEventTime = event.eventTime
                val pointerIndex = event.findPointerIndex(activePointerId)
                if (pointerIndex < 0) {
                    finishPull(cancelled = true)
                    return true
                }
                val current = coordinate(event, pointerIndex)
                val delta = current - lastCoordinate
                lastCoordinate = current
                pullDistancePx = (pullDistancePx - delta * pullEdge).coerceAtLeast(0f)
                onPullChanged(pullEdge, pullDistancePx)
            }

            MotionEvent.ACTION_UP -> finishPull(cancelled = false)
            MotionEvent.ACTION_CANCEL,
            MotionEvent.ACTION_POINTER_DOWN,
            MotionEvent.ACTION_POINTER_UP -> finishPull(cancelled = true)
        }
        return true
    }

    fun cancelPullGesture() {
        if (captured) finishPull(cancelled = true) else resetGesture()
    }

    private fun coordinate(event: MotionEvent, pointerIndex: Int): Float =
        if (verticalPages) event.getY(pointerIndex) else event.getX(pointerIndex)

    private fun finishPull(cancelled: Boolean) {
        val edge = pullEdge
        val distance = pullDistancePx
        resetGesture()
        parent?.requestDisallowInterceptTouchEvent(false)
        if (cancelled) onPullCancelled() else onPullReleased(edge, distance)
    }

    private fun resetGesture() {
        tracking = false
        captured = false
        activePointerId = INVALID_POINTER
        downCoordinate = 0f
        lastCoordinate = 0f
        pullEdge = 0
        pullDistancePx = 0f
        lastEventTime = Long.MIN_VALUE
    }
}
