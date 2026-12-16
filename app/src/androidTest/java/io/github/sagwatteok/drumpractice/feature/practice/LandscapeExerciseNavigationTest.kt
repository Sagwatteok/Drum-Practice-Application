package io.github.sagwatteok.drumpractice.feature.practice

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.sagwatteok.drumpractice.MainActivity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LandscapeExerciseNavigationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun advancedLessonsOpenTheLandscapeScoreAndReturnToTheLibrary() {
        val activity = instrumentation.startActivitySync(
            Intent(instrumentation.targetContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        try {
            instrumentation.runOnMainSync {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
            click("레슨")
            click("16분 싱코페이션")
            find("드럼 가이드")
            find("e")
            assertFalse(root()?.find("DRUM") != null)

            click("연습 선택")
            click("하프타임 셔플")
            find("드럼 가이드")
            find("·")

            click("연습 선택")
            click("필인")
            click("쉼표가 있는 필인")
            find("드럼 가이드")
            assertNotNull(root()?.matching { it.contentDescription?.contains("4분쉼표") == true })
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }

    private fun click(label: String) {
        var node: AccessibilityNodeInfo? = find(label)
        while (node != null && !node.isClickable) node = node.parent
        assertTrue("Cannot open $label", node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true)
    }

    private fun find(label: String): AccessibilityNodeInfo {
        val deadline = SystemClock.elapsedRealtime() + 15_000
        do {
            root()?.find(label)?.let { return it }
            SystemClock.sleep(100)
        } while (SystemClock.elapsedRealtime() < deadline)
        error("Could not find $label in the active window")
    }

    private fun root(): AccessibilityNodeInfo? = instrumentation.uiAutomation.rootInActiveWindow

    private fun AccessibilityNodeInfo.find(label: String): AccessibilityNodeInfo? =
        matching { it.text?.toString() == label || it.contentDescription?.toString() == label }

    private fun AccessibilityNodeInfo.matching(predicate: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (predicate(this)) return this
        for (index in 0 until childCount) {
            getChild(index)?.matching(predicate)?.let { return it }
        }
        return null
    }
}
