package com.example.heavyduty.core.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Schema upgrades that keep the user's data. Every future version bump needs one here: the
 * database no longer falls back to wiping itself on upgrade (see DatabaseModule), because that
 * silently deleted every workout, routine and weigh-in the user had logged.
 */
val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // English catalog name, kept for search once `name` holds the Spanish one.
        db.execSQL("ALTER TABLE exercises ADD COLUMN nameEn TEXT NOT NULL DEFAULT ''")
        // kg/lb per routine exercise (the machine used there) and per logged set.
        db.execSQL("ALTER TABLE routine_exercises ADD COLUMN weightUnit TEXT")
        db.execSQL("ALTER TABLE workout_sets ADD COLUMN weightUnit TEXT")
    }
}

val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // English instructions, shown when the app is in English. Filled from the catalog on
        // the next open (see SeedData.localizeExerciseInstructions).
        db.execSQL("ALTER TABLE exercises ADD COLUMN instructionsEn TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Indices only — no data changes. Names follow Room's index_<table>_<columns> scheme.
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_startTime` ON `workout_sessions` (`startTime`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_status_startTime` ON `workout_sessions` (`status`, `startTime`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sets_exerciseId_completedAt` ON `workout_sets` (`exerciseId`, `completedAt`)")
    }
}

/**
 * workout_sets.exerciseId goes from ON DELETE CASCADE to RESTRICT, so deleting an exercise can
 * never erase its logged history. SQLite can't alter a foreign key: the table is rebuilt with
 * the same columns, rows and ids, then its indices are recreated.
 */
val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE `workout_sets_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sessionId` INTEGER NOT NULL, " +
                "`exerciseId` INTEGER NOT NULL, `setNumber` INTEGER NOT NULL, `reps` INTEGER, `weight` REAL, " +
                "`durationSecs` INTEGER, `distance` REAL, `isCompleted` INTEGER NOT NULL, `completedAt` INTEGER, " +
                "`notes` TEXT NOT NULL, `isWarmup` INTEGER NOT NULL, `effortType` TEXT, `effortValue` REAL, `weightUnit` TEXT, " +
                "FOREIGN KEY(`sessionId`) REFERENCES `workout_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )"
        )
        val columns = "`id`, `sessionId`, `exerciseId`, `setNumber`, `reps`, `weight`, `durationSecs`, `distance`, " +
            "`isCompleted`, `completedAt`, `notes`, `isWarmup`, `effortType`, `effortValue`, `weightUnit`"
        db.execSQL("INSERT INTO `workout_sets_new` ($columns) SELECT $columns FROM `workout_sets`")
        db.execSQL("DROP TABLE `workout_sets`")
        db.execSQL("ALTER TABLE `workout_sets_new` RENAME TO `workout_sets`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sets_sessionId` ON `workout_sets` (`sessionId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sets_exerciseId` ON `workout_sets` (`exerciseId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sets_exerciseId_completedAt` ON `workout_sets` (`exerciseId`, `completedAt`)")
    }
}

/**
 * 19 → 20: date changes to the weekly plan (spec 001). Only creates the new table; nothing that
 * exists is touched.
 */
val MIGRATION_19_20 = object : Migration(19, 20) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `calendar_date_changes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`epochDay` INTEGER NOT NULL, `routineId` INTEGER NOT NULL, `kind` TEXT NOT NULL, " +
                "FOREIGN KEY(`routineId`) REFERENCES `routines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_calendar_date_changes_epochDay_routineId` " +
                "ON `calendar_date_changes` (`epochDay`, `routineId`)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_calendar_date_changes_routineId` ON `calendar_date_changes` (`routineId`)")
    }
}

/**
 * 20 → 21: catalog images pinned to one commit of their repository instead of its moving `main`
 * branch. Only the catalog's own image addresses change; nothing the user wrote is touched.
 */
val MIGRATION_20_21 = object : Migration(20, 21) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val moving = "${CATALOG_MEDIA_REPO}main/"
        val pinned = "$CATALOG_MEDIA_REPO$CATALOG_MEDIA_COMMIT/"
        for (column in listOf("imageUrl", "gifUrl")) {
            db.execSQL(
                "UPDATE `exercises` SET `$column` = ? || substr(`$column`, ?) WHERE substr(`$column`, 1, ?) = ?",
                arrayOf<Any>(pinned, moving.length + 1, moving.length, moving)
            )
        }
    }
}

val ALL_MIGRATIONS = arrayOf(MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21)
