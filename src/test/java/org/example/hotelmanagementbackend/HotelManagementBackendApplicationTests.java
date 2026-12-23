package org.example.hotelmanagementbackend;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// ဒီ test က DB + env (DB_PASSWORD, JWT_SECRET) လိုလို့ ခဏပိတ်ထား၊ 5.2 မှာ Testcontainers နဲ့ အစားထိုးမယ်
// Disabled for now: needs a real DB and env vars. Replaced by a Testcontainers test in step 5.2
@Disabled("Needs PostgreSQL + env vars; replaced by Testcontainers in Phase 5.2")
@SpringBootTest
class HotelManagementBackendApplicationTests {

    @Test
    void contextLoads() {
    }

}
