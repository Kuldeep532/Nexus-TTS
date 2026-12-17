package com.nexus.nivara

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
internal fun ProfileTestingFields(onFillExample: (ProfileTestExample) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = {
                onFillExample(
                    ProfileTestExample(
                        displayName = "Nivara Demo",
                        cycleLength = 29,
                        periodLength = 5,
                        includeLastPeriod = true,
                        lastPeriodStart = LocalDate.now().minusDays(29).toString(),
                        remindersEnabled = true,
                        reminderDays = 3,
                        reminderTime = "9:00 AM",
                        message = "Example details are filled in. You can change them before saving."
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Fill example details")
        }
        Text("These are example details. Review them before saving.")
    }
}
