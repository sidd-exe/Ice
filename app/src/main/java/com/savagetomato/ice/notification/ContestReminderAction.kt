package com.savagetomato.ice.notification

import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.UserSettings

internal suspend fun ContestNotificationScheduler.setContestReminder(
    repository: IceRepository,
    contest: Contest,
    settings: UserSettings,
    scheduled: Boolean
) {
    if (scheduled) scheduleBelledContest(contest, settings) else cancelBelledContest(contest.id)
    repository.setContestReminder(contest.id, scheduled)
}