package com.overklassniy.stankinschedule.ical.data.repository

import com.overklassniy.stankinschedule.schedule.ical.domain.model.ICalCalendar
import com.overklassniy.stankinschedule.schedule.ical.domain.model.ICalDayOfWeek
import com.overklassniy.stankinschedule.schedule.ical.domain.model.ICalEvent
import com.overklassniy.stankinschedule.schedule.ical.domain.model.ICalFrequency
import com.overklassniy.stankinschedule.schedule.ical.domain.model.ICalRecurrenceDate
import com.overklassniy.stankinschedule.schedule.ical.domain.model.ICalSingleDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ICalRepositoryTest {

    @Test
    fun buildICalString_exportsCalendarPropertiesTimeZoneAndSingleEvent() {
        val calendar = ICalCalendar(
            name = "ИДБ-22-01",
            events = listOf(
                ICalEvent(
                    summory = "Математический анализ",
                    description = "Иванов И.И.",
                    location = "0408",
                    date = ICalSingleDate(
                        startTime = "20260901T083000",
                        endTime = "20260901T101000",
                    ),
                )
            ),
        )

        val ics = buildICalString(calendar)

        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("PRODID:-//Unknown//СТАНКИН Расписание//RU"))
        assertTrue(ics.contains("VERSION:2.0"))
        assertTrue(ics.contains("CALSCALE:GREGORIAN"))
        assertTrue(ics.contains("METHOD:PUBLISH"))
        assertTrue(ics.contains("X-WR-CALNAME:ИДБ-22-01"))
        assertTrue(ics.contains("X-WR-TIMEZONE:Europe/Moscow"))

        assertTrue(ics.contains("BEGIN:VTIMEZONE"))
        assertTrue(ics.contains("TZID:Europe/Moscow"))
        assertTrue(ics.contains("BEGIN:STANDARD"))
        assertTrue(ics.contains("TZNAME:MSK"))
        assertTrue(ics.contains("TZOFFSETFROM:+0300"))
        assertTrue(ics.contains("TZOFFSETTO:+0300"))
        assertTrue(ics.contains("DTSTART:19700101T000000"))

        assertTrue(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("SUMMARY:Математический анализ"))
        assertTrue(ics.contains("DESCRIPTION:Иванов И.И."))
        assertTrue(ics.contains("LOCATION:0408"))
        assertTrue(ics.contains("DTSTART;TZID=Europe/Moscow:20260901T083000"))
        assertTrue(ics.contains("DTEND;TZID=Europe/Moscow:20260901T101000"))
        assertTrue(ics.contains("STATUS:CONFIRMED"))
        assertTrue(ics.contains("TRANSP:OPAQUE"))
        assertFalse(ics.contains("RRULE:"))
    }

    @Test
    fun buildICalString_exportsRecurrenceEventWithWeeklyInterval() {
        val calendar = ICalCalendar(
            name = "ИДБ-22-01",
            events = listOf(
                ICalEvent(
                    summory = "Физика",
                    description = "Петров П.П.",
                    location = "0301",
                    date = ICalRecurrenceDate(
                        startTime = "20260901T102000",
                        endTime = "20260901T120000",
                        frequency = ICalFrequency.ICalWeekly(interval = 2),
                        untilDate = "20261225T235959Z",
                        byDay = ICalDayOfWeek.TU,
                    ),
                )
            ),
        )

        val ics = buildICalString(calendar)

        assertTrue(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("SUMMARY:Физика"))
        assertTrue(ics.contains("RRULE:"))
        assertTrue(ics.contains("FREQ=WEEKLY"))
        assertTrue(ics.contains("INTERVAL=2"))
        assertTrue(ics.contains("UNTIL=20261225T235959Z"))
        assertTrue(ics.contains("BYDAY=TU"))
    }

    @Test
    fun buildICalString_acceptsIsoBasicDateTimeWithOffsetFromUseCase() {
        val calendar = ICalCalendar(
            name = "ИДБ-22-01",
            events = listOf(
                ICalEvent(
                    summory = "Программирование",
                    description = "Сидоров С.С.",
                    location = "0205",
                    date = ICalSingleDate(
                        startTime = "20260901T083000+0300",
                        endTime = "20260901T101000+0300",
                    ),
                )
            ),
        )

        val ics = buildICalString(calendar)

        assertTrue(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("SUMMARY:Программирование"))
        assertTrue(ics.contains("DTSTART;TZID=Europe/Moscow:"))
        assertTrue(ics.contains("DTEND;TZID=Europe/Moscow:"))
    }
}
