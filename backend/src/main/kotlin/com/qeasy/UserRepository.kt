package com.qeasy

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import javax.sql.DataSource

interface UserRepository {
    fun findOrCreate(mobile: String): User
}

class PostgresUserRepository(private val dataSource: DataSource) : UserRepository {

    override fun findOrCreate(mobile: String): User = dataSource.connection.use { db ->
        // Does nothing if the number is already registered, so two logins cannot make two users.
        db.prepareStatement("INSERT INTO users (mobile) VALUES (?) ON CONFLICT (mobile) DO NOTHING").use {
            it.setString(1, mobile)
            it.executeUpdate()
        }
        db.prepareStatement(
            "SELECT user_id, name, mobile, role, priority_status FROM users WHERE mobile = ?"
        ).use { query ->
            query.setString(1, mobile)
            query.executeQuery().use { row ->
                check(row.next()) { "User was not saved" }
                User(
                    userId = row.getInt("user_id"),
                    name = row.getString("name"),
                    mobile = row.getString("mobile"),
                    role = row.getString("role"),
                    priorityStatus = row.getString("priority_status"),
                )
            }
        }
    }

    companion object {
        fun connect(url: String, user: String, password: String): PostgresUserRepository {
            val source = HikariDataSource(HikariConfig().apply {
                jdbcUrl = url
                username = user
                this.password = password
                maximumPoolSize = 10
            })
            // Creates the table on first run.
            val schema = object {}.javaClass.getResource("/schema.sql")!!.readText()
            source.connection.use { db -> db.createStatement().use { it.execute(schema) } }
            return PostgresUserRepository(source)
        }
    }
}
