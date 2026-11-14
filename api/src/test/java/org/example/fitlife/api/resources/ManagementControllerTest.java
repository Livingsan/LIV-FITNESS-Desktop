package org.example.fitlife.api.resources;

import org.bson.Document;
import org.bson.types.ObjectId;
import com.mongodb.client.result.UpdateResult;
import org.example.fitlife.api.security.ApiIdentity;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ManagementControllerTest {
    private final MongoTemplate mongo = mock(MongoTemplate.class);
    private final ManagementController controller = new ManagementController(mongo);

    @Test
    void managementAndMemberBookingRoutesHaveRoleGuards() throws Exception {
        assertGuard("createMember", "hasRole('ADMIN')");
        assertGuard("updateProgram", "hasRole('ADMIN')");
        assertGuard("updateMembership", "hasRole('ADMIN')");
        assertGuard("allBookings", "hasRole('ADMIN')");
        assertGuard("createBooking", "hasRole('MEMBER')");
        assertGuard("myBookings", "hasRole('MEMBER')");
        assertGuard("updateOwnBooking", "hasRole('MEMBER')");
        assertGuard("cancelOwnBooking", "hasRole('MEMBER')");
    }

    @Test
    void memberCannotReadOrModifyAnotherMembersBooking() {
        ObjectId bookingId = new ObjectId(), ownerId = new ObjectId(), otherId = new ObjectId();
        Document booking = new Document("_id", bookingId).append("memberId", ownerId).append("bookingStatus", "CONFIRMED");
        when(mongo.findById(bookingId, Document.class, "Bookings")).thenReturn(booking);
        ApiIdentity identity = new ApiIdentity("member-b", "MEMBER", new ObjectId().toHexString(), otherId.toHexString());

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> controller.updateOwnBooking(bookingId.toHexString(), identity, Map.of()));

        assertEquals(404, failure.getStatusCode().value());
        verify(mongo, never()).save(any(Document.class), eq("Bookings"));
        verify(mongo, never()).findById(any(ObjectId.class), eq(Document.class), eq("members"));
    }

    @Test
    void bookingRejectsDateAndTimeOutsideTheProgramSchedule() {
        ObjectId memberId = new ObjectId(), programId = new ObjectId();
        Document member = new Document("_id", memberId).append("fullName", "Member").append("membershipType", "MONTHLY");
        Document program = new Document("_id", programId).append("status", "ACTIVE").append("name", "Yoga")
                .append("fee", 1000).append("maxCapacity", 1)
                .append("schedules", List.of(Map.of("dayOfWeek", "MONDAY", "startTime", "06:00 PM",
                        "endTime", "07:00 PM", "capacity", 1)));
        when(mongo.findById(memberId, Document.class, "members")).thenReturn(member);
        when(mongo.findById(programId, Document.class, "Program")).thenReturn(program);
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        ApiIdentity identity = new ApiIdentity("member", "MEMBER", new ObjectId().toHexString(), memberId.toHexString());

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> controller.createBooking(identity, Map.of("programId", programId.toHexString(),
                        "startDate", monday.toString(), "timeSlot", "08:00 PM - 09:00 PM")));

        assertEquals(400, failure.getStatusCode().value());
        verify(mongo, never()).insert(any(Document.class), eq("Bookings"));
    }

    @Test
    void bookingRejectsDatesOutsideTheProgramAvailabilityWindow() {
        ObjectId memberId = new ObjectId(), programId = new ObjectId();
        Document member = new Document("_id", memberId).append("fullName", "Member").append("membershipType", "MONTHLY");
        Document program = new Document("_id", programId).append("status", "ACTIVE").append("name", "Yoga")
                .append("fee", 1000).append("maxCapacity", 1)
                .append("startDate", LocalDate.now().plusWeeks(2).toString())
                .append("schedules", List.of(Map.of("dayOfWeek", "MONDAY", "startTime", "06:00 PM",
                        "endTime", "07:00 PM", "capacity", 1)));
        when(mongo.findById(memberId, Document.class, "members")).thenReturn(member);
        when(mongo.findById(programId, Document.class, "Program")).thenReturn(program);
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        ApiIdentity identity = new ApiIdentity("member", "MEMBER", new ObjectId().toHexString(), memberId.toHexString());

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> controller.createBooking(identity, Map.of("programId", programId.toHexString(),
                        "startDate", monday.toString(), "timeSlot", "06:00 PM - 07:00 PM")));

        assertEquals(400, failure.getStatusCode().value());
        verify(mongo, never()).insert(any(Document.class), eq("Bookings"));
    }

    @Test
    void programCapacityCannotBeReducedWhileBookingsAreActive() {
        ObjectId programId = new ObjectId();
        Document program = new Document("_id", programId).append("status", "ACTIVE").append("name", "Yoga")
                .append("fee", 1000).append("maxCapacity", 10)
                .append("schedules", List.of(Map.of("dayOfWeek", "MONDAY", "startTime", "06:00 PM",
                        "endTime", "07:00 PM", "capacity", 10)));
        when(mongo.findById(programId, Document.class, "Program")).thenReturn(program);
        when(mongo.exists(any(Query.class), eq("Bookings"))).thenReturn(true);

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> controller.updateProgram(programId.toHexString(), Map.of(
                        "name", "Yoga", "fee", 1000, "maxCapacity", 2,
                        "schedules", List.of(Map.of("dayOfWeek", "MONDAY", "startTime", "06:00 PM",
                                "endTime", "07:00 PM", "capacity", 2)))));

        assertEquals(409, failure.getStatusCode().value());
        verify(mongo, never()).updateFirst(any(Query.class), any(Update.class), eq("Program"));
    }

    @Test
    void bookingRejectsAFullSessionBeforeSaving() {
        ObjectId memberId = new ObjectId(), programId = new ObjectId();
        Document member = new Document("_id", memberId).append("fullName", "Member").append("membershipType", "MONTHLY");
        Document program = new Document("_id", programId).append("status", "ACTIVE").append("name", "Yoga")
                .append("fee", 1000).append("maxCapacity", 1)
                .append("schedules", List.of(Map.of("dayOfWeek", "MONDAY", "startTime", "06:00 PM",
                        "endTime", "07:00 PM", "capacity", 1)));
        when(mongo.findById(memberId, Document.class, "members")).thenReturn(member);
        when(mongo.findById(programId, Document.class, "Program")).thenReturn(program);
        when(mongo.exists(any(Query.class), eq("Bookings"))).thenReturn(false);
        when(mongo.count(any(Query.class), eq("Bookings"))).thenReturn(1L);
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        ApiIdentity identity = new ApiIdentity("member", "MEMBER", new ObjectId().toHexString(), memberId.toHexString());

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> controller.createBooking(identity, Map.of("programId", programId.toHexString(),
                        "startDate", monday.toString(), "timeSlot", "06:00 PM - 07:00 PM")));

        assertEquals(409, failure.getStatusCode().value());
        verify(mongo, never()).insert(any(Document.class), eq("Bookings"));
    }

    @Test
    void programRejectsOverlappingWeeklySlotsOnTheServer() {
        Map<String, Object> program = Map.of("name", "Yoga", "fee", 1000, "maxCapacity", 10,
                "schedules", List.of(
                        Map.of("dayOfWeek", "MONDAY", "startTime", "06:00 PM", "endTime", "07:00 PM", "capacity", 10),
                        Map.of("dayOfWeek", "Monday", "startTime", "06:30 PM", "endTime", "07:30 PM", "capacity", 10)));

        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> controller.createProgram(program));

        assertEquals(400, failure.getStatusCode().value());
        verify(mongo, never()).insert(any(Document.class), eq("Program"));
    }

    @Test
    void legacyProgramsExposeTheirSingleScheduleWithoutInventingDateBounds() {
        ObjectId programId = new ObjectId();
        Document legacyProgram = new Document("_id", programId).append("name", "Yoga").append("status", "ACTIVE")
                .append("scheduleDay", "Tuesday").append("startTime", "06:00 PM")
                .append("endTime", "07:00 PM").append("maxCapacity", 12);
        when(mongo.findById(programId, Document.class, "Program")).thenReturn(legacyProgram);

        Map<String, Object> response = controller.program(programId.toHexString());

        assertNull(response.get("startDate"));
        assertNull(response.get("endDate"));
        Map<?, ?> schedule = (Map<?, ?>) ((List<?>) response.get("schedules")).get(0);
        assertEquals("Tuesday", schedule.get("dayOfWeek"));
        assertEquals("06:00 PM", schedule.get("startTime"));
        assertEquals("07:00 PM", schedule.get("endTime"));
        assertEquals(12, schedule.get("capacity"));
    }

    @Test
    void bookingClaimsCapacityAtomicallyBeforeInsertingTheBooking() {
        ObjectId memberId = new ObjectId(), programId = new ObjectId();
        Document member = new Document("_id", memberId).append("fullName", "Member").append("membershipType", "MONTHLY");
        Document program = new Document("_id", programId).append("status", "ACTIVE").append("name", "Yoga")
                .append("fee", 1000).append("maxCapacity", 1)
                .append("schedules", List.of(Map.of("dayOfWeek", "MONDAY", "startTime", "06:00 PM",
                        "endTime", "07:00 PM", "capacity", 1)));
        UpdateResult result = mock(UpdateResult.class);
        when(result.getModifiedCount()).thenReturn(1L);
        when(mongo.findById(memberId, Document.class, "members")).thenReturn(member);
        when(mongo.findById(programId, Document.class, "Program")).thenReturn(program);
        when(mongo.exists(any(Query.class), eq("Bookings"))).thenReturn(false);
        when(mongo.count(any(Query.class), eq("Bookings"))).thenReturn(0L);
        when(mongo.updateFirst(any(Query.class), any(Update.class), eq("Program"))).thenReturn(result);
        when(mongo.insert(any(Document.class), eq("Bookings"))).thenAnswer(call -> call.getArgument(0));
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        ApiIdentity identity = new ApiIdentity("member", "MEMBER", new ObjectId().toHexString(), memberId.toHexString());

        controller.createBooking(identity, Map.of("programId", programId.toHexString(),
                "startDate", monday.toString(), "timeSlot", "06:00 PM - 07:00 PM"));

        var queryCaptor = org.mockito.ArgumentCaptor.forClass(Query.class);
        verify(mongo, times(2)).updateFirst(queryCaptor.capture(), any(Update.class), eq("Program"));
        assertTrue(queryCaptor.getAllValues().get(0).getQueryObject().toJson().contains("$expr"));
        org.mockito.InOrder order = inOrder(mongo);
        order.verify(mongo).updateFirst(any(Query.class), any(Update.class), eq("Program"));
        order.verify(mongo).insert(any(Document.class), eq("Bookings"));
    }

    private void assertGuard(String methodName, String expected) throws Exception {
        Method method = java.util.Arrays.stream(ManagementController.class.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(methodName)).findFirst().orElseThrow();
        PreAuthorize guard = method.getAnnotation(PreAuthorize.class);
        assertNotNull(guard, methodName);
        assertEquals(expected, guard.value());
    }
}
