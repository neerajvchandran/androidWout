package com.example.woutx.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // e.g. Chest, Back, Shoulders, Biceps, Triceps, Legs, Calves, Abs
    val equipment: String, // e.g. Barbell, Dumbbell, Machine, Cable, Bodyweight
    val notes: String? = null,
    val isCustom: Boolean = true
)
