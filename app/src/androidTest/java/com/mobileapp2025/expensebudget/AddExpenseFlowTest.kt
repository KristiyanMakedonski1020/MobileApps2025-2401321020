package com.mobileapp2025.expensebudget

import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onData
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isPlatformPopup
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mobileapp2025.expensebudget.data.local.AppDatabase
import org.hamcrest.Matchers.anything
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Main scenario: open the app, add an expense through the form,
 * and check that it appears in the list.
 */
@RunWith(AndroidJUnit4::class)
class AddExpenseFlowTest {

    /** Starts every test with an empty expense list (the categories stay). */
    @Before
    fun clearExpenses() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppDatabase.getInstance(context).openHelper.writableDatabase
            .execSQL("DELETE FROM expenses")
    }

    @Test
    fun addedExpenseAppearsInTheList() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.text_empty)).check(matches(isDisplayed()))

            onView(withId(R.id.fab_add)).perform(click())
            onView(withId(R.id.edit_amount)).perform(replaceText("123.45"), closeSoftKeyboard())
            onView(withId(R.id.auto_category)).perform(click())
            onData(anything()).inRoot(isPlatformPopup()).atPosition(0).perform(click())
            onView(withId(R.id.button_save)).perform(scrollTo(), click())

            onView(withText("€123.45")).check(matches(isDisplayed()))
        }
    }
}
