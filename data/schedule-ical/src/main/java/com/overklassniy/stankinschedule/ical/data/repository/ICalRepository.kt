package com.overklassniy.stankinschedule.ical.data.repository

import android.content.Context
import androidx.core.net.toUri
import com.overklassniy.stankinschedule.schedule.ical.domain.model.ICalCalendar
import com.overklassniy.stankinschedule.schedule.ical.domain.model.ICalEvent
import com.overklassniy.stankinschedule.schedule.ical.domain.model.ICalFrequency
import com.overklassniy.stankinschedule.schedule.ical.domain.model.ICalRecurrenceDate
import com.overklassniy.stankinschedule.schedule.ical.domain.repository.ICalExporter
import dagger.hilt.android.qualifiers.ApplicationContext
import net.fortuna.ical4j.model.Calendar
import net.fortuna.ical4j.model.ComponentList
import net.fortuna.ical4j.model.ParameterList
import net.fortuna.ical4j.model.PropertyList
import net.fortuna.ical4j.model.Recur
import net.fortuna.ical4j.model.component.Standard
import net.fortuna.ical4j.model.component.VEvent
import net.fortuna.ical4j.model.component.VTimeZone
import net.fortuna.ical4j.model.property.Description
import net.fortuna.ical4j.model.property.DtEnd
import net.fortuna.ical4j.model.property.DtStart
import net.fortuna.ical4j.model.property.Location
import net.fortuna.ical4j.model.property.ProdId
import net.fortuna.ical4j.model.property.RRule
import net.fortuna.ical4j.model.property.Sequence
import net.fortuna.ical4j.model.property.Summary
import net.fortuna.ical4j.model.property.TzId
import net.fortuna.ical4j.model.property.TzName
import net.fortuna.ical4j.model.property.TzOffsetFrom
import net.fortuna.ical4j.model.property.TzOffsetTo
import net.fortuna.ical4j.model.property.Uid
import net.fortuna.ical4j.model.property.XProperty
import net.fortuna.ical4j.model.property.immutable.ImmutableCalScale
import net.fortuna.ical4j.model.property.immutable.ImmutableMethod
import net.fortuna.ical4j.model.property.immutable.ImmutableStatus
import net.fortuna.ical4j.model.property.immutable.ImmutableTransp
import net.fortuna.ical4j.model.property.immutable.ImmutableVersion
import net.fortuna.ical4j.util.RandomUidGenerator
import java.time.temporal.Temporal
import javax.inject.Inject

/**
 * Репозиторий для работы с экспортом расписания в формат iCal (.ics).
 *
 * @param context Контекст приложения для доступа к ContentResolver
 */
class ICalRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) : ICalExporter {

    /**
     * Экспортирует календарь в файл iCal по указанному пути.
     *
     * Алгоритм:
     * 1. Создает объект Calendar из библиотеки ical4j.
     * 2. Заполняет свойства календаря (ProdId, Version, TimeZone и т.д.).
     * 3. Добавляет VTimeZone.
     * 4. Генерирует и добавляет события (VEvent) из переданного календаря.
     * 5. Записывает полученную строку календаря в файл по URI.
     *
     * @param calendar Объект календаря с данными расписания
     * @param path Строковый URI, куда нужно сохранить файл
     * @throws IllegalAccessException Если не удалось получить дескриптор файла
     */
    override suspend fun export(calendar: ICalCalendar, path: String) {
        val ical = buildICalString(calendar)

        context.contentResolver.openOutputStream(path.toUri()).use { stream ->
            if (stream == null) throw IllegalAccessException("Failed to get file descriptor")

            stream.bufferedWriter().use { writer ->
                writer.write(ical)
            }
        }
    }
}

/**
 * Сериализует [ICalCalendar] в строку формата iCalendar (.ics).
 *
 * @param calendar Объект календаря с данными расписания.
 * @return Строковое представление календаря iCal.
 */
internal fun buildICalString(calendar: ICalCalendar): String {
    val standard = Standard(
        PropertyList(
            listOf(
                TzName(calendar.timeZoneName),
                TzOffsetFrom(calendar.timeZoneOffset),
                TzOffsetTo(calendar.timeZoneOffset),
                DtStart<Temporal>("19700101T000000"),
            )
        )
    )

    val timeZone = VTimeZone(
        PropertyList(
            listOf(
                TzId(calendar.timeZone),
                XProperty("X-LIC-LOCATION", calendar.timeZone),
            )
        ),
        ComponentList(listOf(standard))
    )

    val generator = RandomUidGenerator()
    val components = buildList {
        add(timeZone)
        calendar.events.forEach { event ->
            add(createEvent(generator.generateUid(), calendar, event))
        }
    }

    return Calendar(
        PropertyList(
            listOf(
                ProdId(calendar.prodId),
                ImmutableVersion.VERSION_2_0,
                ImmutableCalScale.GREGORIAN,
                ImmutableMethod.PUBLISH,
                XProperty("X-WR-CALNAME", calendar.name),
                XProperty("X-WR-CALDESC", "Расписание ${calendar.name}"),
                XProperty("X-WR-TIMEZONE", calendar.timeZone),
            )
        ),
        ComponentList(components)
    ).toString()
}

private fun createEvent(uid: Uid, calendar: ICalCalendar, event: ICalEvent): VEvent {
    val properties = buildList {
        add(uid)
        add(Summary(event.summory))
        add(Description(event.description))
        add(Location(event.location))
        add(DtStart<Temporal>(timeZoneParameterList(calendar.timeZone), event.date.startTime))
        add(DtEnd<Temporal>(timeZoneParameterList(calendar.timeZone), event.date.endTime))
        add(Sequence(0))
        add(ImmutableStatus.VEVENT_CONFIRMED)
        add(ImmutableTransp.OPAQUE)

        val date = event.date
        if (date is ICalRecurrenceDate) {
            add(createRRule(date))
        }
    }
    return VEvent(PropertyList(properties))
}

/**
 * Создает правило повторения события (RRule).
 *
 * Алгоритм:
 * 1. Формирует строку правила (FREQ, UNTIL, INTERVAL, BYDAY).
 * 2. Создает объект RRule.
 *
 * @param date Дата с параметрами повторения
 * @return RRule Объект правила повторения ical4j
 */
private fun createRRule(date: ICalRecurrenceDate): RRule<Temporal> {
    return RRule(
        Recur(
            buildString {
                append("FREQ=WEEKLY;")
                append("UNTIL=${date.untilDate};")
                val frequency = date.frequency
                if (frequency is ICalFrequency.ICalWeekly && frequency.interval > 1) {
                    append("INTERVAL=${frequency.interval};")
                }
                append("BYDAY=${date.byDay.tag}")
            }
        )
    )
}

private fun timeZoneParameterList(timeZone: String): ParameterList {
    return ParameterList(listOf(net.fortuna.ical4j.model.parameter.TzId(timeZone)))
}
