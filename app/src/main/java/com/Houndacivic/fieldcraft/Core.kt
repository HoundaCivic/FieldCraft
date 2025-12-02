package com.Houndacivic.fieldcraft

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/* -----------------------------
   Data models
------------------------------ */
data class Article(
    val id: Int = 0,
    val title: String,
    val summary: String,
    val tags: String,
    val updatedUtc: Long,
    val author: String
)

/* ------------------------------------------------------------
   SQLite helper with safe, incremental migrations + onOpen fix
   Schema v6:

   articles(
     id INTEGER PK AUTOINCREMENT,
     title TEXT NOT NULL,
     summary TEXT NOT NULL DEFAULT '',
     tags TEXT NOT NULL DEFAULT '',
     updatedUtc INTEGER NOT NULL,
     author TEXT NOT NULL DEFAULT ''
   )

   users(
     id INTEGER PK AUTOINCREMENT,
     email TEXT NOT NULL UNIQUE,
     password TEXT NOT NULL,
     displayName TEXT NOT NULL DEFAULT '',
     isAdmin INTEGER NOT NULL DEFAULT 0
   )
------------------------------------------------------------ */
class FieldCraftDbHelper(ctx: Context) :
    SQLiteOpenHelper(ctx, "fieldcraft.db", null, /* DB VERSION */ 6) {

    override fun onCreate(db: SQLiteDatabase) {
        createArticles(db)
        createUsers(db)
        // Seed fresh installs
        seedIfEmpty(db)
    }

    // Defensive: ensure schema is correct every time DB is opened
    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        ensureArticlesShape(db)
        if (!tableExists(db, "users")) createUsers(db)
        ensureUsersShape(db)
        // Seed only if tables exist but are empty
        seedIfEmpty(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Articles columns introduced gradually
        if (oldVersion < 2) safeAddColumn(db, "articles", "tags", "TEXT NOT NULL DEFAULT ''")
        if (oldVersion < 3) {
            safeAddColumn(
                db,
                table = "articles",
                name = "updatedUtc",
                definition = "INTEGER NOT NULL DEFAULT 0"
            )

        }
        if (oldVersion < 4) safeAddColumn(db, "articles", "summary", "TEXT NOT NULL DEFAULT ''")

        // Users table introduced later
        if (oldVersion < 5 && !tableExists(db, "users")) createUsers(db)

        // Final sanity pass
        ensureArticlesShape(db)
        ensureUsersShape(db)

        // If someone upgrades from an old version and has an empty DB, seed it
        seedIfEmpty(db)
    }

    /* ----------------- Schema creators ----------------- */

    private fun createArticles(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS articles(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                summary TEXT NOT NULL DEFAULT '',
                tags TEXT NOT NULL DEFAULT '',
                updatedUtc INTEGER NOT NULL,
                author TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
    }

    private fun createUsers(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS users(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                email TEXT NOT NULL UNIQUE,
                password TEXT NOT NULL,
                displayName TEXT NOT NULL DEFAULT '',
                isAdmin INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    /* ----------------- Articles: CRUD + search ----------------- */

    fun insertArticle(title: String, summary: String, tags: String, author: String) {
        writableDatabase.compileStatement(
            """
            INSERT INTO articles (title, summary, tags, updatedUtc, author)
            VALUES (?, ?, ?, ?, ?)
            """.trimIndent()
        ).apply {
            bindString(1, title)
            bindString(2, summary)
            bindString(3, tags)
            bindLong(4, System.currentTimeMillis())
            bindString(5, author)
        }.executeInsert()
    }

    fun updateArticle(a: Article) {
        writableDatabase.compileStatement(
            """
            UPDATE articles
               SET title = ?, summary = ?, tags = ?, updatedUtc = ?, author = ?
             WHERE id = ?
            """.trimIndent()
        ).apply {
            bindString(1, a.title)
            bindString(2, a.summary)
            bindString(3, a.tags)
            bindLong(4, System.currentTimeMillis())
            bindString(5, a.author)
            bindLong(6, a.id.toLong())
        }.executeUpdateDelete()
    }

    fun deleteArticle(id: Int) {
        writableDatabase.compileStatement("DELETE FROM articles WHERE id = ?")
            .apply { bindLong(1, id.toLong()) }
            .executeUpdateDelete()
    }

    fun searchArticles(query: String): List<Article> {
        val q = "%$query%"
        val res = mutableListOf<Article>()
        readableDatabase.rawQuery(
            """
            SELECT id, title, summary, tags, updatedUtc, author
              FROM articles
             WHERE title   LIKE ?
                OR summary LIKE ?
                OR tags    LIKE ?
             ORDER BY updatedUtc DESC
            """.trimIndent(),
            arrayOf(q, q, q)
        ).use { c ->
            while (c.moveToNext()) {
                res += Article(
                    id = c.getInt(0),
                    title = c.getString(1),
                    summary = c.getString(2),
                    tags = c.getString(3),
                    updatedUtc = c.getLong(4),
                    author = c.getString(5)
                )
            }
        }
        return res
    }

    /* ----------------- Users: helpers used by Login/Settings ----------------- */

    fun userExistsByEmail(email: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM users WHERE email = ? LIMIT 1",
            arrayOf(email)
        ).use { return it.moveToFirst() }
    }

    fun insertUser(email: String, password: String, displayName: String, isAdmin: Boolean = false) {
        writableDatabase.compileStatement(
            """
            INSERT INTO users (email, password, displayName, isAdmin)
            VALUES (?, ?, ?, ?)
            """.trimIndent()
        ).apply {
            bindString(1, email)
            bindString(2, password) // per assignment week: plaintext OK
            bindString(3, displayName)
            bindLong(4, if (isAdmin) 1 else 0)
        }.executeInsert()
    }

    fun verifyUser(email: String, password: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM users WHERE email = ? AND password = ? LIMIT 1",
            arrayOf(email, password)
        ).use { return it.moveToFirst() }
    }

    fun displayNameFor(email: String): String {
        readableDatabase.rawQuery(
            "SELECT displayName FROM users WHERE email = ? LIMIT 1",
            arrayOf(email)
        ).use { c ->
            return if (c.moveToFirst()) {
                val dn = c.getString(0) ?: ""
                if (dn.isBlank()) email else dn
            } else email
        }
    }

    fun setDisplayName(email: String, displayName: String) {
        writableDatabase.compileStatement(
            "UPDATE users SET displayName = ? WHERE email = ?"
        ).apply {
            bindString(1, displayName)
            bindString(2, email)
        }.executeUpdateDelete()
    }

    fun setAdmin(email: String, isAdmin: Boolean) {
        writableDatabase.compileStatement(
            "UPDATE users SET isAdmin = ? WHERE email = ?"
        ).apply {
            bindLong(1, if (isAdmin) 1 else 0)
            bindString(2, email)
        }.executeUpdateDelete()
    }

    fun isAdmin(email: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT isAdmin FROM users WHERE email = ? LIMIT 1",
            arrayOf(email)
        ).use { c -> return c.moveToFirst() && c.getInt(0) == 1 }
    }

    /* ----------------- Seeding helpers ----------------- */

    private fun seedIfEmpty(db: SQLiteDatabase) {
        // If there are already articles or users, do nothing
        val articleCount = singleLongQuery(db, "SELECT COUNT(*) FROM articles")
        val userCount = if (tableExists(db, "users")) {
            singleLongQuery(db, "SELECT COUNT(*) FROM users")
        } else {
            0L
        }

        if (userCount == 0L) {
            seedDefaultAdmin(db)
        }

        if (articleCount == 0L) {
            seedSampleArticles(db)
        }
    }

    private fun seedDefaultAdmin(db: SQLiteDatabase) {
        val stmt = db.compileStatement(
            """
            INSERT INTO users (email, password, displayName, isAdmin)
            VALUES (?, ?, ?, ?)
            """.trimIndent()
        )
        stmt.bindString(1, "admin@fieldcraft.local")
        stmt.bindString(2, "admin123") // can be swapped to hashed later
        stmt.bindString(3, "Admin")
        stmt.bindLong(4, 1L)
        stmt.executeInsert()
    }

    private fun seedSampleArticles(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()

        fun seedArticle(title: String, category: String, body: String, author: String = "System") {
            val summary = ArticleAnalyzer.buildSummary(body, 220)
            val tagsList = ArticleAnalyzer.suggestTagsFromText(body, 6)
            val tags = tagsList.joinToString(",")

            val stmt = db.compileStatement(
                """
                INSERT INTO articles (title, summary, tags, updatedUtc, author)
                VALUES (?, ?, ?, ?, ?)
                """.trimIndent()
            )
            stmt.bindString(1, "$category: $title")
            stmt.bindString(2, summary)
            stmt.bindString(3, tags)
            stmt.bindLong(4, now)
            stmt.bindString(5, author)
            stmt.executeInsert()
        }

        seedArticle(
            title = "Basic Airsoft Safety",
            category = "Safety",
            body = """
                Airsoft safety begins with proper eye protection and field etiquette.
                Always use an ANSI-rated full seal eye pro, keep your barrel pointed in
                a safe direction, and follow the field's engagement rules. Never fire
                at anyone who is not wearing protection and treat every replica as if
                it is always loaded.
            """.trimIndent()
        )

        seedArticle(
            title = "Understanding AEG Gearboxes",
            category = "Maintenance",
            body = """
                AEG gearboxes are the heart of most electric airsoft replicas. Inside
                you will find three gears, a piston, spring, and motor working together
                to compress air and launch the BB. Regular shimming, lubrication, and
                inspection of the wiring will extend the life of your build and prevent
                failures during longer games.
            """.trimIndent()
        )

        seedArticle(
            title = "Hop-Up Adjustment Guide",
            category = "Tuning",
            body = """
                Hop-up applies backspin to your BB so it can travel further on a flat
                trajectory. Start with a clean barrel and quality BBs. Fire a short
                test group and adjust the hop in small increments until the BBs fly
                straight with a slight late rise instead of immediately climbing or
                diving. Make adjustments at the field, not just in your backyard.
            """.trimIndent()
        )

        seedArticle(
            title = "Beginner Loadout Recommendations",
            category = "Gear",
            body = """
                New airsoft players should prioritize safety and comfort before complex
                gear. Start with eye protection, a comfortable pair of boots, a basic
                chest rig, and a way to carry water. As you gain experience you can add
                mission-specific pouches, radios, and upgraded replicas that fit your
                play style rather than copying someone else’s kit.
            """.trimIndent()
        )

        seedArticle(
            title = "Field Etiquette and Call Your Hits",
            category = "Community",
            body = """
                Airsoft depends on an honor system. Calling your hits keeps the game fun
                for everyone and maintains the reputation of your local field. When in
                doubt, take the hit and walk back with your hand or dead rag raised.
                Communicate clearly, avoid overshooting close players, and remember that
                you are representing the community to new players and field owners.
            """.trimIndent()
        )
    }

    private fun singleLongQuery(db: SQLiteDatabase, sql: String): Long {
        db.rawQuery(sql, null).use { c ->
            return if (c.moveToFirst()) c.getLong(0) else 0L
        }
    }

    /* ----------------- Internal helpers ----------------- */

    private fun ensureArticlesShape(db: SQLiteDatabase) {
        // defensively add any missing columns
        safeAddColumn(db, "articles", "summary", "TEXT NOT NULL DEFAULT ''")
        safeAddColumn(db, "articles", "tags", "TEXT NOT NULL DEFAULT ''")
        safeAddColumn(db, "articles", "updatedUtc", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn(db, "articles", "author", "TEXT NOT NULL DEFAULT ''")

        // rebuild if still malformed (very old/corrupt installs)
        if (!hasAllColumns(db, "articles", listOf("id", "title", "summary", "tags", "updatedUtc", "author"))) {
            db.execSQL("ALTER TABLE articles RENAME TO articles_old")
            createArticles(db)
            db.execSQL(
                """
                INSERT INTO articles (id, title, summary, tags, updatedUtc, author)
                SELECT id,
                       title,
                       COALESCE(summary, ''),
                       COALESCE(tags, ''),
                       COALESCE(updatedUtc, 0),
                       COALESCE(author, '')
                  FROM articles_old
                """.trimIndent()
            )
            db.execSQL("DROP TABLE articles_old")
        }
    }

    private fun ensureUsersShape(db: SQLiteDatabase) {
        // Create if missing
        if (!tableExists(db, "users")) {
            createUsers(db)
            return
        }
        // Add expected columns if they don't exist (camelCase)
        safeAddColumn(db, "users", "displayName", "TEXT NOT NULL DEFAULT ''")
        safeAddColumn(db, "users", "isAdmin", "INTEGER NOT NULL DEFAULT 0")

        // Migrate legacy snake_case columns if present
        val hasLegacyDisplay = columnExists(db, "users", "display_name")
        val hasDisplay = columnExists(db, "users", "displayName")
        if (hasLegacyDisplay && hasDisplay) {
            db.execSQL("UPDATE users SET displayName = COALESCE(display_name, displayName)")
        }
        val hasLegacyIsAdmin = columnExists(db, "users", "is_admin")
        val hasIsAdmin = columnExists(db, "users", "isAdmin")
        if (hasLegacyIsAdmin && hasIsAdmin) {
            db.execSQL("UPDATE users SET isAdmin = COALESCE(is_admin, isAdmin)")
        }

        // Final sanity pass: if shape is still wrong, rebuild users table and migrate data
        if (!hasAllColumns(db, "users", listOf("id", "email", "password", "displayName", "isAdmin"))) {
            db.execSQL("ALTER TABLE users RENAME TO users_old")
            createUsers(db)

            // Build a defensive INSERT ... SELECT that only references columns that exist in users_old
            val hasId = columnExists(db, "users_old", "id")
            val hasEmail = columnExists(db, "users_old", "email")
            val hasPassword = columnExists(db, "users_old", "password")
            val hasDisplayCamel = columnExists(db, "users_old", "displayName")
            val hasDisplaySnake = columnExists(db, "users_old", "display_name")
            val hasIsAdminCamel = columnExists(db, "users_old", "isAdmin")
            val hasIsAdminSnake = columnExists(db, "users_old", "is_admin")

            val idExpr = if (hasId) "id" else "NULL"
            val emailExpr = if (hasEmail) "email" else "''"
            val passwordExpr = if (hasPassword) "password" else "''"
            val displayExpr = when {
                hasDisplayCamel -> "displayName"
                hasDisplaySnake -> "display_name"
                else -> "''"
            }
            val isAdminExpr = when {
                hasIsAdminCamel -> "isAdmin"
                hasIsAdminSnake -> "is_admin"
                else -> "0"
            }

            val insertSql = """
                INSERT INTO users (id, email, password, displayName, isAdmin)
                SELECT 
                    $idExpr,
                    $emailExpr,
                    $passwordExpr,
                    $displayExpr,
                    $isAdminExpr
                FROM users_old
            """.trimIndent()

            db.execSQL(insertSql)
            db.execSQL("DROP TABLE users_old")
        }
    }

    private fun safeAddColumn(db: SQLiteDatabase, table: String, name: String, definition: String) {
        if (!columnExists(db, table, name)) {
            db.execSQL("ALTER TABLE $table ADD COLUMN $name $definition")
        }
    }

    private fun columnExists(db: SQLiteDatabase, table: String, name: String): Boolean {
        db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            val idx = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (c.getString(idx).equals(name, ignoreCase = true)) return true
            }
        }
        return false
    }

    private fun hasAllColumns(db: SQLiteDatabase, table: String, cols: List<String>): Boolean {
        db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            val have = mutableSetOf<String>()
            val idx = c.getColumnIndex("name")
            while (c.moveToNext()) have += c.getString(idx)
            return have.containsAll(cols.toSet())
        }
    }

    private fun tableExists(db: SQLiteDatabase, table: String): Boolean {
        db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(table)
        ).use { return it.moveToFirst() }
    }
}
