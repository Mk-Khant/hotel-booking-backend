package org.example.hotelmanagementbackend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Integration test: Postgres အစစ်ကို Docker ထဲမှာ ဖွင့် (Testcontainers), Flyway V1..V8 run,
// ပြီးတော့ HTTP request တွေနဲ့ app တစ်ခုလုံးကို စစ်တယ်။
// Real PostgreSQL in Docker (Testcontainers) + real Flyway + the full Spring app, driven through HTTP requests.
// ဒီ test က သူ့ကိုယ်ပိုင် DB သုံးတာမို့ မင်းရဲ့ docker compose DB ကို လုံးဝ မထိဘူး။
// It uses its own throw-away database and never touches your docker compose data.
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class HotelFlowIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        // test အတွက်ပဲ သုံးတဲ့ အတုသော့ (a fake key used only in tests, 32 bytes)
        registry.add("app.jwt.secret", () -> Base64.getEncoder()
                .encodeToString("integration-test-secret-key-32by".getBytes(StandardCharsets.UTF_8)));
    }

    private static final String AUTH = "Authorization";
    private static final String STRONG_PASSWORD = "Strong@1234";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final LocalDate checkIn = LocalDate.now().plusDays(30);
    private final LocalDate checkOut = checkIn.plusDays(2);

    // ---------- helpers ----------

    private String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String login(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + objectMapper.readTree(body).get("token").asText();
    }

    private String adminToken() throws Exception {
        return login("admin", "admin@123"); // DataInitializer က ဖန်တီးပေးတဲ့ dev admin
    }

    // register + login => token
    private String newGuestToken() throws Exception {
        String username = unique("guest");
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", STRONG_PASSWORD,
                                "email", username + "@test.com", "phoneNumber", "123"))))
                .andExpect(status().isOk());
        return login(username, STRONG_PASSWORD);
    }

    private String createRoom(String adminToken, int totalRooms) throws Exception {
        String name = unique("Room");
        mvc.perform(multipart("/api/rooms")
                        .param("roomName", name)
                        .param("roomDescription", "test room")
                        .param("fees", "100")
                        .param("totalRooms", String.valueOf(totalRooms))
                        .param("maxGuests", "2")
                        .header(AUTH, adminToken))
                .andExpect(status().isCreated());
        return name;
    }

    private ResultActions book(String token, String roomName) throws Exception {
        MockMultipartFile receipt = new MockMultipartFile(
                "imageBase64", "receipt.png", "image/png", new byte[]{1, 2, 3});
        return mvc.perform(multipart("/api/bookings")
                .file(receipt)
                .param("customerName", "Test Guest")
                .param("roomName", roomName)
                .param("checkInDate", checkIn.toString())
                .param("checkOutDate", checkOut.toString())
                .header(AUTH, token));
    }

    private JsonNode adminList(String path, String adminToken) throws Exception {
        String body = mvc.perform(get(path).header(AUTH, adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    private int roomIdOf(String roomName, String adminToken) throws Exception {
        for (JsonNode room : adminList("/api/rooms", adminToken)) {
            if (roomName.equals(room.get("roomName").asText())) {
                return room.get("roomId").asInt();
            }
        }
        throw new AssertionError("room not found: " + roomName);
    }

    private int bookingIdOf(String roomName, String adminToken) throws Exception {
        for (JsonNode booking : adminList("/api/bookings", adminToken)) {
            if (roomName.equals(booking.get("roomName").asText())) {
                return booking.get("bookingId").asInt();
            }
        }
        throw new AssertionError("booking not found for room: " + roomName);
    }

    private ResultActions setStatus(String token, int bookingId, String status) throws Exception {
        return mvc.perform(put("/api/bookings/{id}/status", bookingId)
                .param("status", status)
                .header(AUTH, token));
    }

    // ---------- tests ----------

    @Test
    @DisplayName("Flyway applied every migration (V1 to V8) on a real PostgreSQL")
    void flywayAppliedAllMigrations() {
        Integer applied = jdbcTemplate.queryForObject(
                "select count(*) from flyway_schema_history where success = true", Integer.class);

        assertTrue(applied != null && applied >= 8, "expected at least 8 migrations but found " + applied);
    }

    @Test
    @DisplayName("Full flow: book -> room full -> availability 0 -> approve -> final decision")
    void fullBookingFlow() throws Exception {
        String admin = adminToken();
        String guest = newGuestToken();
        String room = createRoom(admin, 1); // ဒီအမျိုးအစားက အခန်း ၁ ခန်းပဲ

        book(guest, room).andExpect(status().isCreated());

        // ရက်တူတူ ထပ်ယူရင် အခန်းပြည့်နေပြီ (same dates again: no room left)
        book(guest, room).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("no " + room)));

        // Availability search က 0 ပြမယ် (public endpoint, no token)
        mvc.perform(get("/api/rooms/available")
                        .param("checkIn", checkIn.toString())
                        .param("checkOut", checkOut.toString())
                        .param("roomName", room))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].availableRooms").value(0));

        // Guest က ကိုယ်တိုင် approve မလုပ်နိုင် (a guest cannot approve)
        int bookingId = bookingIdOf(room, admin);
        setStatus(guest, bookingId, "APPROVED").andExpect(status().isForbidden());

        // Admin approve => 200, ထပ်ပြောင်းရင် 409 (decided bookings are final)
        setStatus(admin, bookingId, "APPROVED").andExpect(status().isOk());
        setStatus(admin, bookingId, "REJECTED").andExpect(status().isConflict());

        // Guest ကိုယ့် booking မှာ APPROVED မြင်ရမယ်
        mvc.perform(get("/api/bookings").header(AUTH, guest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("APPROVED"));
    }

    @Test
    @DisplayName("A rejected booking gives the room back")
    void rejectedBookingFreesTheRoom() throws Exception {
        String admin = adminToken();
        String guest = newGuestToken();
        String room = createRoom(admin, 1);

        book(guest, room).andExpect(status().isCreated());
        setStatus(admin, bookingIdOf(room, admin), "REJECTED").andExpect(status().isOk());

        book(guest, room).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("A room type with active bookings cannot be deleted; without bookings it can")
    void roomDeleteGuard() throws Exception {
        String admin = adminToken();
        String guest = newGuestToken();
        String room = createRoom(admin, 1);
        int roomId = roomIdOf(room, admin);

        book(guest, room).andExpect(status().isCreated());
        mvc.perform(delete("/api/rooms/{id}", roomId).header(AUTH, admin))
                .andExpect(status().isConflict());

        setStatus(admin, bookingIdOf(room, admin), "REJECTED").andExpect(status().isOk());
        mvc.perform(delete("/api/rooms/{id}", roomId).header(AUTH, admin))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Booking without an E-Receipt is refused with a clear message")
    void bookingNeedsReceipt() throws Exception {
        String admin = adminToken();
        String guest = newGuestToken();
        String room = createRoom(admin, 2);

        mvc.perform(multipart("/api/bookings")
                        .param("customerName", "Test Guest")
                        .param("roomName", room)
                        .param("checkInDate", checkIn.toString())
                        .param("checkOutDate", checkOut.toString())
                        .header(AUTH, guest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("E-Receipt")));
    }

    @Test
    @DisplayName("Two rooms of the same type exist: the third booking is refused")
    void thirdBookingIsRefusedWhenTwoRoomsExist() throws Exception {
        String admin = adminToken();
        String guest = newGuestToken();
        String room = createRoom(admin, 2);

        book(guest, room).andExpect(status().isCreated());
        book(guest, room).andExpect(status().isCreated());
        book(guest, room).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Role rules: 401 without token, 403 for the wrong role, guests see only their own bookings")
    void roleRules() throws Exception {
        String admin = adminToken();
        String guestA = newGuestToken();
        String guestB = newGuestToken();
        String room = createRoom(admin, 5);

        // token မပါ => 401
        mvc.perform(get("/api/bookings")).andExpect(status().isUnauthorized());
        // Guest က room ဆောက်၊ staff စာရင်းကြည့် မရ => 403
        mvc.perform(multipart("/api/rooms")
                        .param("roomName", unique("Hack"))
                        .param("roomDescription", "x")
                        .param("fees", "1")
                        .header(AUTH, guestA))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/staff").header(AUTH, guestA)).andExpect(status().isForbidden());

        // ကိုယ့် booking ပဲမြင် (each guest sees only own bookings)
        book(guestA, room).andExpect(status().isCreated());
        book(guestB, room).andExpect(status().isCreated());
        mvc.perform(get("/api/bookings").header(AUTH, guestA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("A receptionist can approve; a disabled receptionist cannot log in")
    void receptionistLifecycle() throws Exception {
        String admin = adminToken();
        String guest = newGuestToken();
        String room = createRoom(admin, 2);
        String username = unique("recep");

        String created = mvc.perform(post("/api/admin/staff")
                        .header(AUTH, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", STRONG_PASSWORD,
                                "email", username + "@test.com", "phoneNumber", "123"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int staffId = objectMapper.readTree(created).get("id").asInt();

        // Receptionist က approve လုပ်နိုင်
        String receptionist = login(username, STRONG_PASSWORD);
        book(guest, room).andExpect(status().isCreated());
        setStatus(receptionist, bookingIdOf(room, admin), "APPROVED").andExpect(status().isOk());

        // Admin က ပိတ်လိုက်ရင် login မဝင်နိုင်တော့ (403)
        mvc.perform(put("/api/admin/staff/{id}/enabled", staffId)
                        .param("value", "false")
                        .header(AUTH, admin))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", STRONG_PASSWORD))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Register refuses a weak password")
    void registerRefusesWeakPassword() throws Exception {
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", unique("weak"), "password", "12345678",
                                "email", "weak@test.com", "phoneNumber", "1"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Wrong password gives 401")
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "admin", "password", "definitely-wrong"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Availability search refuses past or reversed dates")
    void availabilityValidatesDates() throws Exception {
        mvc.perform(get("/api/rooms/available")
                        .param("checkIn", LocalDate.now().minusDays(1).toString())
                        .param("checkOut", checkOut.toString()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/rooms/available")
                        .param("checkIn", checkOut.toString())
                        .param("checkOut", checkIn.toString()))
                .andExpect(status().isBadRequest());
    }
}
