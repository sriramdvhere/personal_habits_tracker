package com.personal.habitstracker.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nature
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.Yard
import androidx.compose.ui.graphics.vector.ImageVector

data class HabitIcon(val key: String, val icon: ImageVector)

val HabitIconRegistry: List<HabitIcon> = listOf(
    HabitIcon("fitness",   Icons.Filled.FitnessCenter),
    HabitIcon("run",       Icons.Filled.DirectionsRun),
    HabitIcon("bike",      Icons.Filled.DirectionsBike),
    HabitIcon("swim",      Icons.Filled.Pool),
    HabitIcon("walk",      Icons.Filled.DirectionsWalk),
    HabitIcon("yoga",      Icons.Filled.SelfImprovement),
    HabitIcon("book",      Icons.Filled.MenuBook),
    HabitIcon("study",     Icons.Filled.School),
    HabitIcon("write",     Icons.Filled.Edit),
    HabitIcon("code",      Icons.Filled.Code),
    HabitIcon("music",     Icons.Filled.MusicNote),
    HabitIcon("art",       Icons.Filled.Brush),
    HabitIcon("cook",      Icons.Filled.Restaurant),
    HabitIcon("water",     Icons.Filled.WaterDrop),
    HabitIcon("sleep",     Icons.Filled.Bedtime),
    HabitIcon("meditate",  Icons.Filled.Spa),
    HabitIcon("heart",     Icons.Filled.Favorite),
    HabitIcon("star",      Icons.Filled.Star),
    HabitIcon("check",     Icons.Filled.CheckCircle),
    HabitIcon("money",     Icons.Filled.AttachMoney),
    HabitIcon("savings",   Icons.Filled.Savings),
    HabitIcon("work",      Icons.Filled.Work),
    HabitIcon("home",      Icons.Filled.Home),
    HabitIcon("clean",     Icons.Filled.CleaningServices),
    HabitIcon("garden",    Icons.Filled.Yard),
    HabitIcon("pet",       Icons.Filled.Pets),
    HabitIcon("phone",     Icons.Filled.PhoneAndroid),
    HabitIcon("social",    Icons.Filled.People),
    HabitIcon("nature",    Icons.Filled.Nature),
    HabitIcon("sun",       Icons.Filled.WbSunny),
    HabitIcon("moon",      Icons.Filled.NightlightRound),
    HabitIcon("camera",    Icons.Filled.PhotoCamera),
    HabitIcon("game",      Icons.Filled.SportsEsports),
    HabitIcon("sport",     Icons.Filled.SportsSoccer),
    HabitIcon("medicine",  Icons.Filled.LocalPharmacy),
    HabitIcon("calendar",  Icons.Filled.CalendarToday),
    HabitIcon("timer",     Icons.Filled.Timer),
    HabitIcon("chart",     Icons.Filled.BarChart),
    HabitIcon("target",    Icons.Filled.TrackChanges),
    HabitIcon("trophy",    Icons.Filled.EmojiEvents),
)

fun habitIconByKey(key: String): ImageVector =
    HabitIconRegistry.find { it.key == key }?.icon ?: HabitIconRegistry.first().icon
