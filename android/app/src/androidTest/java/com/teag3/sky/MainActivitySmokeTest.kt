package com.teag3.sky

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.ActivityTestRule
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {
    @get:Rule
    val activityRule = ActivityTestRule(MainActivity::class.java)

    @Test
    fun mainScreenShowsCoreArabicSections() {
        onView(withText("TEaG3sky")).check(matches(isDisplayed()))
        onView(withText("التحكم الصوتي")).check(matches(isDisplayed()))
        onView(withText("النموذج المحلي")).check(matches(isDisplayed()))
        onView(withText("إعداد الذكاء الاصطناعي السحابي والمحادثة")).check(matches(isDisplayed()))
    }

    @Test
    fun cloudSettingsScreenOpensAndShowsConfiguration() {
        onView(withText("إعداد الذكاء الاصطناعي السحابي والمحادثة")).perform(
            androidx.test.espresso.action.ViewActions.click()
        )
        onView(withText("الذكاء الاصطناعي السحابي")).check(matches(isDisplayed()))
        onView(withText("حفظ الإعدادات المشفرة")).check(matches(isDisplayed()))
    }
}
