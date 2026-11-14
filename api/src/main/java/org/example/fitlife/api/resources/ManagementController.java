package org.example.fitlife.api.resources;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.example.fitlife.api.security.ApiIdentity;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Array;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.*;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api")
public class ManagementController {
    private final MongoTemplate mongo;

    public ManagementController(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    private Document programForBooking(Document booking) {
        ObjectId programId = booking.getObjectId("programId");
        if (programId != null) return findById("Program", programId.toHexString());
        Document program = mongo.findOne(Query.query(Criteria.where("name").is(booking.getString("program"))),
                Document.class, "Program");
        if (program == null) notFound();
        return program;
    }

    private static void validateMembership(String type, LocalDate start, LocalDate end, double price) {
        if (!Set.of("MONTHLY", "QUARTERLY", "ANNUAL").contains(type))
            badRequest("Membership type must be MONTHLY, QUARTERLY, or ANNUAL.");
        if (end.isBefore(start)) badRequest("Membership end date must not precede its start date.");
        if (price < 0) badRequest("Membership price cannot be negative.");
    }

    private static void validateStaff(Document d) {
        if (blank(d.getString("name")) || blank(d.getString("position"))) badRequest("Staff name and position are required.");
        if (number(d.get("salary"), 0) < 0) badRequest("Staff salary cannot be negative.");
    }

    private static void validateMember(Document d) {
        if (blank(d.getString("fullName")) || blank(d.getString("email"))) badRequest("Member name and email are required.");
        if (!d.getString("email").matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) badRequest("Enter a valid member email.");
        if (number(d.get("age"), 0) < 0 || number(d.get("age"), 0) > 120) badRequest("Member age must be between 0 and 120.");
    }

    @GetMapping("/programs")
    public List<Map<String, Object>> programs() {
        Query query = new Query(new Criteria().orOperator(
                Criteria.where("status").exists(false), Criteria.where("status").regex("^ACTIVE$", "i")));
        return mongo.find(query, Document.class, "Program").stream().map(ManagementController::publicProgram).toList();
    }

    @GetMapping("/programs/{id}")
    public Map<String, Object> program(@PathVariable String id) {
        Document d = findById("Program", id);
        if (!"ACTIVE".equalsIgnoreCase(defaultValue(d.getString("status"), "ACTIVE"))) notFound();
        return publicProgram(d);
    }

    @GetMapping("/programs/{id}/availability")
    public Map<String, Object> programAvailability(@PathVariable String id, @RequestParam String date,
                                                   @RequestParam(required = false) String timeSlot,
                                                   @RequestParam(required = false) String excludeBookingId) {
        Document program = findById("Program", id);
        if (!"ACTIVE".equalsIgnoreCase(defaultValue(program.getString("status"), "ACTIVE")))
            return Map.of("available", false, "remaining", 0, "capacity", 0);
        LocalDate sessionDate = date(date, null);
        if (sessionDate == null || sessionDate.isBefore(LocalDate.now())) badRequest("Booking date must be today or later.");
        if (program.get("startDate") != null && sessionDate.isBefore(date(program.get("startDate"), sessionDate))
                || program.get("endDate") != null && sessionDate.isAfter(date(program.get("endDate"), sessionDate)))
            return Map.of("available", false, "remaining", 0, "capacity", 0);
        int capacity = number(program.get("maxCapacity"), 15);
        if (timeSlot != null && !timeSlot.isBlank()) {
            boolean valid = false;
            Object raw = program.get("schedules");
            if (raw instanceof List<?> schedules) for (Object value : schedules) {
                if (!(value instanceof Map<?, ?> schedule)) continue;
                String day = defaultValue(firstNonBlank(string(schedule.get("dayOfWeek")), string(schedule.get("day"))), "");
                String range = formatTime(schedule.get("startTime")) + " - " + formatTime(schedule.get("endTime"));
                if (day.equalsIgnoreCase(sessionDate.getDayOfWeek().name()) && range.equalsIgnoreCase(timeSlot)) {
                    valid = true;
                    capacity = Math.min(capacity, number(schedule.get("capacity"), capacity));
                    break;
                }
            }
            if (!valid) {
                String day = defaultValue(program.getString("scheduleDay"), "Monday");
                String range = formatTime(program.get("startTime")) + " - " + formatTime(program.get("endTime"));
                valid = day.equalsIgnoreCase(sessionDate.getDayOfWeek().name()) && range.equalsIgnoreCase(timeSlot);
            }
            if (!valid) return Map.of("available", false, "remaining", 0, "capacity", 0);
            LocalTime startTime = parseTime(timeSlot.split("\\s+-\\s+", 2)[0]);
            if (sessionDate.equals(LocalDate.now()) && startTime != null && !LocalTime.now().isBefore(startTime))
                return Map.of("available", false, "remaining", 0, "capacity", capacity);
        }
        Criteria sameProgram = new Criteria().orOperator(Criteria.where("programId").is(program.getObjectId("_id")),
                Criteria.where("program").is(program.getString("name")));
        Query occupied = Query.query(new Criteria().andOperator(sameProgram,
                Criteria.where("startDate").is(sessionDate.toString()),
                Criteria.where("bookingStatus").ne("CANCELLED")));
        if (timeSlot != null && !timeSlot.isBlank()) occupied.addCriteria(Criteria.where("timeSlot").is(timeSlot));
        ObjectId excluded = excludeBookingId != null && ObjectId.isValid(excludeBookingId) ? new ObjectId(excludeBookingId) : null;
        if (excluded != null) occupied.addCriteria(Criteria.where("_id").ne(excluded));
        long count = mongo.count(occupied, "Bookings");
        List<Document> reservationList = new ArrayList<>();
        Object rawReservations = program.get("capacityReservations");
        if (rawReservations instanceof Document allSlots) {
            for (String key : allSlots.keySet()) {
                Object values = allSlots.get(key);
                if (!(values instanceof List<?> slotEntries)) continue;
                List<Document> entries = new ArrayList<>();
                for (Object value : slotEntries) if (value instanceof Document entry) entries.add(entry);
                if (timeSlot != null && !timeSlot.isBlank()
                        && !key.equals(slotKey(new Document("startDate", sessionDate.toString()).append("timeSlot", timeSlot))))
                    continue;
                if (timeSlot == null || timeSlot.isBlank()) {
                    entries.removeIf(entry -> !sessionDate.toString().equals(entry.getString("startDate")));
                }
                pruneReservations(program, key, entries);
                reservationList.addAll(entries);
            }
        }
        long tracked = reservationList.stream().filter(entry -> entry.getObjectId("bookingId") != null
                && !entry.getObjectId("bookingId").equals(excluded)
                && mongo.exists(Query.query(Criteria.where("_id").is(entry.getObjectId("bookingId"))), "Bookings"))
                .count();
        long reservations = reservationList.stream().filter(entry -> entry.getObjectId("bookingId") != null
                && !entry.getObjectId("bookingId").equals(excluded)).count();
        long legacyCount = Math.max(0, count - tracked);
        int remaining = Math.max(0, capacity - (int) (legacyCount + reservations));
        return Map.of("available", remaining > 0, "remaining", remaining, "capacity", capacity);
    }

    @GetMapping("/programs/{id}/availability/next")
    public Map<String, Object> nextProgramAvailability(@PathVariable String id) {
        Document program = findById("Program", id);
        if (!"ACTIVE".equalsIgnoreCase(defaultValue(program.getString("status"), "ACTIVE")))
            return Map.of("available", false, "remaining", 0, "capacity", 0);
        List<Map<?, ?>> schedules = new ArrayList<>();
        Object raw = program.get("schedules");
        if (raw instanceof List<?> list)
            for (Object value : list) if (value instanceof Map<?, ?> schedule) schedules.add(schedule);
        if (schedules.isEmpty()) schedules.add(Map.of(
                "dayOfWeek", defaultValue(program.getString("scheduleDay"), "Monday"),
                "startTime", formatTime(program.get("startTime")),
                "endTime", formatTime(program.get("endTime")),
                "capacity", number(program.get("maxCapacity"), 15)));

        LocalDate today = LocalDate.now();
        LocalDate firstAllowed = date(program.get("startDate"), today);
        if (firstAllowed.isBefore(today)) firstAllowed = today;
        LocalDate lastAllowed = date(program.get("endDate"), LocalDate.MAX);
        int minimumRemaining = Integer.MAX_VALUE;
        int selectedCapacity = 0;
        for (Map<?, ?> schedule : schedules) {
            String dayText = firstNonBlank(string(schedule.get("dayOfWeek")), string(schedule.get("day")));
            DayOfWeek day;
            try { day = DayOfWeek.valueOf(defaultValue(dayText, "").toUpperCase(Locale.ROOT)); }
            catch (IllegalArgumentException invalidDay) { continue; }
            String timeSlot = formatTime(schedule.get("startTime")) + " - " + formatTime(schedule.get("endTime"));
            LocalTime startTime = parseTime(formatTime(schedule.get("startTime")));
            if (startTime == null) continue;
            LocalDate occurrence = firstAllowed.with(java.time.temporal.TemporalAdjusters.nextOrSame(day));
            if (occurrence.equals(today) && !LocalTime.now().isBefore(startTime))
                occurrence = occurrence.plusWeeks(1);
            if (occurrence.isAfter(lastAllowed)) continue;
            Map<String, Object> availability = programAvailability(id, occurrence.toString(), timeSlot, null);
            int remaining = number(availability.get("remaining"), 0);
            if (remaining < minimumRemaining) {
                minimumRemaining = remaining;
                selectedCapacity = number(availability.get("capacity"), number(program.get("maxCapacity"), 15));
            }
        }
        if (minimumRemaining == Integer.MAX_VALUE) return Map.of("available", false, "remaining", 0, "capacity", 0);
        return Map.of("available", minimumRemaining > 0, "remaining", minimumRemaining, "capacity", selectedCapacity);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/programs")
    public List<Map<String, Object>> allPrograms() {
        return mongo.findAll(Document.class, "Program").stream().map(ManagementController::publicProgram).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/programs/{id}")
    public Map<String, Object> getProgramForAdmin(@PathVariable String id) {
        return publicProgram(findById("Program", id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/programs")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createProgram(@RequestBody Map<String, Object> body) {
        Document d = record(body);
        d.remove("_id");
        validateProgram(d);
        if (mongo.exists(Query.query(Criteria.where("name").regex("^" + Pattern.quote(d.getString("name")) + "$", "i")), "Program"))
            conflict("Program name already exists.");
        d.put("status", defaultValue(d.getString("status"), "ACTIVE"));
        mongo.insert(d, "Program");
        return publicProgram(d);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/programs/{id}")
    public Map<String, Object> updateProgram(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Document old = findById("Program", id);
        Document update = new Document(old);
        update.putAll(record(body));
        update.remove("_id");
        validateProgram(update);
        List<String> guardedFields = List.of("maxCapacity", "schedules", "scheduleDay", "startTime", "endTime",
                "startDate", "endDate", "status", "name");
        boolean schedulingChange = guardedFields.stream().anyMatch(field -> !Objects.equals(old.get(field), update.get(field)));
        if (schedulingChange) {
            Criteria relatedProgram = new Criteria().orOperator(
                    Criteria.where("programId").is(old.getObjectId("_id")),
                    Criteria.where("program").is(old.getString("name")));
            if (mongo.exists(Query.query(new Criteria().andOperator(relatedProgram,
                    Criteria.where("bookingStatus").ne("CANCELLED"))), "Bookings")
                    || hasCapacityReservations(old.get("capacityReservations")))
                conflict("Program scheduling, dates, status, name, and capacity cannot change while bookings are active.");
            if (!Objects.equals(old.getString("name"), update.getString("name"))
                    && mongo.exists(Query.query(Criteria.where("name").regex(
                    "^" + Pattern.quote(update.getString("name")) + "$", "i")
                    .and("_id").ne(old.getObjectId("_id"))), "Program"))
                conflict("Program name already exists.");
        }
        Update changes = new Update();
        update.forEach((key, value) -> {
            if (!"_id".equals(key) && !"capacityReservations".equals(key)) changes.set(key, value);
        });
        Query updateQuery = Query.query(Criteria.where("_id").is(old.getObjectId("_id")));
        if (schedulingChange) {
            for (String field : guardedFields) {
                if (old.containsKey(field)) updateQuery.addCriteria(Criteria.where(field).is(old.get(field)));
                else updateQuery.addCriteria(Criteria.where(field).exists(false));
            }
            if (old.containsKey("capacityReservations"))
                updateQuery.addCriteria(Criteria.where("capacityReservations").is(old.get("capacityReservations")));
            else updateQuery.addCriteria(Criteria.where("capacityReservations").exists(false));
        }
        if (mongo.updateFirst(updateQuery, changes, "Program").getMatchedCount() == 0)
            conflict("Program changed while you were editing it. Refresh and try again.");
        return publicProgram(findById("Program", id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/programs/{id}")
    public Map<String, String> deleteProgram(@PathVariable String id) {
        Document d = findById("Program", id);
        if (mongo.exists(Query.query(new Criteria().andOperator(new Criteria().orOperator(
                Criteria.where("programId").is(d.getObjectId("_id")), Criteria.where("program").is(d.getString("name"))),
                Criteria.where("bookingStatus").ne("CANCELLED"))), "Bookings")) conflict("Program has active bookings.");
        String previousStatus = defaultValue(d.getString("status"), "ACTIVE");
        mongo.updateFirst(Query.query(Criteria.where("_id").is(d.getObjectId("_id"))),
                new Update().set("status", "INACTIVE"), "Program");
        Document inactive = findById("Program", id);
        if (hasCapacityReservations(inactive.get("capacityReservations"))) {
            mongo.updateFirst(Query.query(Criteria.where("_id").is(d.getObjectId("_id"))),
                    new Update().set("status", previousStatus), "Program");
            conflict("Program has a booking operation in progress.");
        }
        mongo.remove(inactive, "Program");
        return message("Program deleted.");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/staff")
    public List<Map<String, Object>> staff() {
        return mongo.findAll(Document.class, "Staff").stream().map(ManagementController::publicRecord).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/staff/trainers")
    public List<Map<String, Object>> trainers() {
        return mongo.find(Query.query(Criteria.where("position").regex("^TRAINER$", "i")), Document.class, "Staff")
                .stream().map(ManagementController::publicRecord).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/staff/{id}")
    public Map<String, Object> getStaff(@PathVariable String id) {
        return publicRecord(findById("Staff", id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/staff")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createStaff(@RequestBody Map<String, Object> body) {
        Document d = record(body);
        d.remove("id");
        d.remove("_id");
        validateStaff(d);
        mongo.insert(d, "Staff");
        return publicRecord(d);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/staff/{id}")
    public Map<String, Object> updateStaff(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Document old = findById("Staff", id), d = record(body);
        validateStaff(d);
        d.put("_id", old.getObjectId("_id"));
        mongo.save(d, "Staff");
        return publicRecord(d);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/staff/{id}")
    public Map<String, String> deleteStaff(@PathVariable String id) {
        Document d = findById("Staff", id);
        if (mongo.exists(Query.query(Criteria.where("trainerId").is(d.getObjectId("_id"))), "Program")
                || mongo.exists(Query.query(Criteria.where("trainer").is(d.getString("name"))), "Program"))
            conflict("Staff member is assigned to a program.");
        mongo.remove(d, "Staff");
        return message("Staff deleted.");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/members")
    public List<Map<String, Object>> members() {
        return mongo.findAll(Document.class, "members").stream().map(ManagementController::publicRecord).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/members/{id}")
    public Map<String, Object> getMember(@PathVariable String id) {
        return publicRecord(findById("members", id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/members")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createMember(@RequestBody Map<String, Object> body) {
        Document d = record(body);
        d.remove("id");
        d.remove("_id");
        validateMember(d);
        if (mongo.exists(Query.query(Criteria.where("email").regex("^" + Pattern.quote(d.getString("email")) + "$", "i")), "members"))
            conflict("Email already exists.");
        LocalDate start = date(d.get("membershipStartDate"), LocalDate.now());
        String type = defaultValue(d.getString("membershipType"), "MONTHLY").toUpperCase(Locale.ROOT);
        validateMembership(type, start, date(d.get("membershipEndDate"), membershipEnd(start, type)),
                number(d.get("membershipPrice"), membershipPrice(type)));
        d.put("membershipType", type);
        d.put("membershipStartDate", start.toString());
        d.put("membershipEndDate", date(d.get("membershipEndDate"), membershipEnd(start, type)).toString());
        d.put("membershipPrice", number(d.get("membershipPrice"), membershipPrice(type)));
        d.put("joinDate", date(d.get("joinDate"), LocalDate.now()).toString());
        d.put("status", defaultValue(d.getString("status"), "ACTIVE"));
        mongo.insert(d, "members");
        try {
            saveMembershipFromMember(d);
        } catch (RuntimeException failure) {
            try {
                mongo.remove(Query.query(Criteria.where("memberId").is(d.getObjectId("_id"))), "memberships");
                mongo.remove(Query.query(Criteria.where("_id").is(d.getObjectId("_id"))), "members");
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
            throw failure;
        }
        return publicRecord(d);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/members/{id}")
    public Map<String, Object> updateMember(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Document old = findById("members", id), d = record(body);
        validateMember(d);
        if (mongo.exists(Query.query(Criteria.where("email").regex("^" + Pattern.quote(d.getString("email")) + "$", "i")
                .and("_id").ne(old.getObjectId("_id"))), "members")) conflict("Email already exists.");
        d.put("_id", old.getObjectId("_id"));
        d.putIfAbsent("loginId", old.get("loginId"));
        d.putIfAbsent("username", old.get("username"));
        mongo.save(d, "members");
        synchronizeCurrentMembership(d);
        return publicRecord(d);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/members/{id}")
    public Map<String, String> deleteMember(@PathVariable String id) {
        Document d = findById("members", id);
        if (mongo.exists(Query.query(new Criteria().andOperator(new Criteria().orOperator(
                Criteria.where("memberId").is(d.getObjectId("_id")), Criteria.where("fullName").is(d.getString("fullName"))),
                Criteria.where("bookingStatus").ne("CANCELLED"))), "Bookings")) conflict("Member has active bookings.");
        mongo.remove(d, "members");
        mongo.remove(Query.query(Criteria.where("memberId").is(d.getObjectId("_id"))), "memberships");
        return message("Member deleted.");
    }

    @GetMapping("/members/me/memberships")
    @PreAuthorize("hasRole('MEMBER')")
    public List<Map<String, Object>> ownMemberships(@AuthenticationPrincipal ApiIdentity identity) {
        ObjectId memberId = currentMember(identity);
        return mongo.find(Query.query(Criteria.where("memberId").is(memberId)), Document.class, "memberships")
                .stream().map(ManagementController::publicRecord).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/memberships")
    public List<Map<String, Object>> memberships() {
        return mongo.findAll(Document.class, "memberships").stream().map(ManagementController::publicRecord).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/memberships/{id}")
    public Map<String, Object> getMembership(@PathVariable String id) {
        return publicRecord(findById("memberships", id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/members/{id}/memberships")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addMembership(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Document member = findById("members", id), d = record(body);
        d.remove("id");
        d.remove("_id");
        d.put("memberId", member.getObjectId("_id"));
        String type = defaultValue(d.getString("membershipType"), "MONTHLY").toUpperCase(Locale.ROOT);
        LocalDate start = date(d.get("startDate"), LocalDate.now());
        validateMembership(type, start, date(d.get("endDate"), membershipEnd(start, type)),
                number(d.get("price"), membershipPrice(type)));
        d.put("membershipType", type);
        d.put("startDate", start.toString());
        d.put("endDate", date(d.get("endDate"), membershipEnd(start, type)).toString());
        d.put("price", number(d.get("price"), membershipPrice(type)));
        d.put("status", "ACTIVE");
        mongo.insert(d, "memberships");
        member.put("membershipType", type);
        member.put("membershipStartDate", d.getString("startDate"));
        member.put("membershipEndDate", d.getString("endDate"));
        member.put("membershipPrice", d.get("price"));
        member.put("status", "ACTIVE");
        mongo.save(member, "members");
        return publicRecord(d);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/memberships/{id}")
    public Map<String, Object> updateMembership(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Document membership = findById("memberships", id);
        Document member = findById("members", membership.getObjectId("memberId").toHexString());
        Document changed = record(body);
        changed.put("_id", membership.getObjectId("_id"));
        changed.put("memberId", membership.getObjectId("memberId"));
        String type = defaultValue(changed.getString("membershipType"), membership.getString("membershipType"))
                .toUpperCase(Locale.ROOT);
        LocalDate start = date(changed.get("startDate"), date(membership.get("startDate"), LocalDate.now()));
        changed.put("membershipType", type);
        changed.put("startDate", start.toString());
        changed.put("endDate", date(changed.get("endDate"), membershipEnd(start, type)).toString());
        changed.put("price", number(changed.get("price"), number(membership.get("price"), membershipPrice(type))));
        changed.put("status", defaultValue(changed.getString("status"), "ACTIVE"));
        validateMembership(type, start, date(changed.get("endDate"), start), number(changed.get("price"), 0));
        mongo.save(changed, "memberships");
        if (Objects.equals(member.get("membershipEndDate"), membership.get("endDate"))) {
            member.put("membershipType", type);
            member.put("membershipStartDate", changed.get("startDate"));
            member.put("membershipEndDate", changed.get("endDate"));
            member.put("membershipPrice", changed.get("price"));
            member.put("status", changed.get("status"));
            mongo.save(member, "members");
        }
        return publicRecord(changed);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/memberships/{id}")
    public Map<String, String> deleteMembership(@PathVariable String id) {
        mongo.remove(findById("memberships", id), "memberships");
        return message("Membership deleted.");
    }

    @GetMapping("/bookings/mine")
    @PreAuthorize("hasRole('MEMBER')")
    public List<Map<String, Object>> myBookings(@AuthenticationPrincipal ApiIdentity identity) {
        return bookingsFor(currentMember(identity));
    }

    @PostMapping("/bookings")
    @PreAuthorize("hasRole('MEMBER')")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createBooking(@AuthenticationPrincipal ApiIdentity identity, @RequestBody Map<String, Object> body) {
        ObjectId memberId = currentMember(identity);
        Document member = findById("members", memberId.toHexString());
        Document booking = bookingFromRequest(body, member, null);
        booking.put("_id", new ObjectId());
        Document program = findById("Program", booking.get("programId").toString());
        reserve(program, booking, null);
        try {
            mongo.insert(booking, "Bookings");
            confirmReservation(program, booking);
        } catch (RuntimeException e) {
            release(program, booking);
            throw e;
        }
        return publicRecord(booking);
    }

    @PutMapping("/bookings/{id}")
    @PreAuthorize("hasRole('MEMBER')")
    public Map<String, Object> updateOwnBooking(@PathVariable String id, @AuthenticationPrincipal ApiIdentity identity,
                                                @RequestBody Map<String, Object> body) {
        ObjectId memberId = currentMember(identity);
        Document existing = findById("Bookings", id);
        if (!memberId.equals(existing.getObjectId("memberId"))) notFound();
        if ("CANCELLED".equalsIgnoreCase(existing.getString("bookingStatus"))) conflict("Cancelled booking cannot be changed.");
        if ("COMPLETED".equalsIgnoreCase(existing.getString("bookingStatus"))) conflict("Completed bookings cannot be changed.");
        Document member = findById("members", memberId.toHexString());
        Document revised = bookingFromRequest(body, member, existing);
        Document oldProgram = findById("Program", existing.getObjectId("programId").toHexString());
        Document newProgram = findById("Program", revised.getObjectId("programId").toHexString());
        boolean moved = !Objects.equals(existing.getObjectId("programId"), revised.getObjectId("programId"))
                || !Objects.equals(existing.getString("startDate"), revised.getString("startDate"))
                || !Objects.equals(existing.getString("timeSlot"), revised.getString("timeSlot"));
        if (moved) reserve(newProgram, revised, existing.getObjectId("_id"));
        else revised.remove("_computedCapacity");
        revised.put("_id", existing.getObjectId("_id"));
        revised.put("memberId", memberId);
        revised.put("paymentStatus", existing.get("paymentStatus", "PENDING"));
        revised.put("paymentMethod", existing.get("paymentMethod", "CASH"));
        revised.put("paymentDate", existing.get("paymentDate"));
        revised.put("amountPaid", existing.get("amountPaid", 0.0));
        Query updateQuery = Query.query(Criteria.where("_id").is(existing.getObjectId("_id"))
                .and("memberId").is(memberId).and("bookingStatus").is(existing.getString("bookingStatus"))
                .and("programId").is(existing.getObjectId("programId"))
                .and("startDate").is(existing.getString("startDate"))
                .and("timeSlot").is(existing.getString("timeSlot")));
        Update update = new Update();
        revised.forEach((key, value) -> { if (!"_id".equals(key)) update.set(key, value); });
        Document saved = mongo.findAndModify(updateQuery, update, FindAndModifyOptions.options().returnNew(true),
                Document.class, "Bookings");
        if (saved == null) {
            if (moved) release(newProgram, revised);
            conflict("Booking changed while you were editing it. Refresh and try again.");
        }
        if (moved) {
            confirmReservation(newProgram, revised);
            release(oldProgram, existing);
        }
        return publicRecord(saved);
    }

    @DeleteMapping("/bookings/{id}")
    @PreAuthorize("hasRole('MEMBER')")
    public Map<String, String> cancelOwnBooking(@PathVariable String id, @AuthenticationPrincipal ApiIdentity identity) {
        Document booking = findById("Bookings", id);
        if (!currentMember(identity).equals(booking.getObjectId("memberId"))) notFound();
        if ("COMPLETED".equalsIgnoreCase(booking.getString("bookingStatus"))) conflict("Completed bookings cannot be cancelled.");
        if (!"CANCELLED".equalsIgnoreCase(booking.getString("bookingStatus"))) {
            Query target = Query.query(Criteria.where("_id").is(booking.getObjectId("_id"))
                    .and("memberId").is(booking.getObjectId("memberId"))
                    .and("bookingStatus").is(booking.getString("bookingStatus"))
                    .and("programId").is(booking.get("programId"))
                    .and("startDate").is(booking.getString("startDate"))
                    .and("timeSlot").is(booking.getString("timeSlot")));
            Document cancelled = mongo.findAndModify(target, new Update().set("bookingStatus", "CANCELLED"),
                    FindAndModifyOptions.options().returnNew(true), Document.class, "Bookings");
            if (cancelled == null) conflict("Booking changed while you were editing it. Refresh and try again.");
            release(findById("Program", booking.getObjectId("programId").toHexString()), booking);
        }
        return message("Booking cancelled.");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/bookings")
    public List<Map<String, Object>> allBookings() {
        return mongo.findAll(Document.class, "Bookings").stream().map(ManagementController::publicRecord).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/bookings/{id}")
    public Map<String, Object> getBooking(@PathVariable String id) {
        return publicRecord(findById("Bookings", id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/bookings/{id}")
    public Map<String, Object> updateBookingAsAdmin(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Document booking = findById("Bookings", id);
        Object programRequest = body.get("programId");
        ObjectId oldProgramId = booking.getObjectId("programId");
        String oldProgramIdHex = oldProgramId == null ? null : oldProgramId.toHexString();
        boolean scheduleChanged = programRequest != null && !Objects.equals(programRequest.toString(), oldProgramIdHex)
                || body.containsKey("startDate") && !Objects.equals(string(body.get("startDate")), booking.getString("startDate"))
                || body.containsKey("timeSlot") && !Objects.equals(string(body.get("timeSlot")), booking.getString("timeSlot"));
        if (scheduleChanged && "COMPLETED".equalsIgnoreCase(booking.getString("bookingStatus")))
            conflict("Completed bookings cannot be changed.");
        if (scheduleChanged && "CANCELLED".equalsIgnoreCase(booking.getString("bookingStatus"))
                && !"CONFIRMED".equalsIgnoreCase(string(body.get("bookingStatus"))))
            conflict("A cancelled booking must be confirmed when it is rescheduled.");
        if (scheduleChanged) booking = rescheduleAdminBooking(booking, body);
        if (body.containsKey("bookingStatus")) {
            String status = String.valueOf(body.get("bookingStatus")).toUpperCase(Locale.ROOT);
            if (!Set.of("CONFIRMED", "CANCELLED", "COMPLETED").contains(status)) badRequest("Invalid booking status.");
            boolean wasCancelled = "CANCELLED".equalsIgnoreCase(booking.getString("bookingStatus"));
            if ("COMPLETED".equalsIgnoreCase(booking.getString("bookingStatus"))
                    && !status.equalsIgnoreCase(booking.getString("bookingStatus")))
                conflict("Completed bookings cannot be changed.");
            if (!wasCancelled && status.equals("CANCELLED"))
                release(programForBooking(booking), booking);
            Document reactivatedProgram = null;
            if (wasCancelled && !status.equals("CANCELLED")) {
                reactivatedProgram = programForBooking(booking);
                if (!scheduleChanged) {
                    booking.put("_computedCapacity", validateExistingBookingSchedule(reactivatedProgram, booking));
                    reserve(reactivatedProgram, booking, null);
                }
            }
            booking.put("bookingStatus", status);
            try {
                mongo.save(booking, "Bookings");
                if (reactivatedProgram != null) confirmReservation(reactivatedProgram, booking);
            } catch (RuntimeException e) {
                if (reactivatedProgram != null) release(reactivatedProgram, booking);
                throw e;
            }
        }

        if (body.containsKey("paymentStatus")) {
            String status = String.valueOf(body.get("paymentStatus")).toUpperCase(Locale.ROOT);
            if (!Set.of("PENDING", "PAID", "PARTIAL", "REFUNDED").contains(status)) badRequest("Invalid payment status.");
            booking.put("paymentStatus", status);
        }
        if (body.containsKey("paymentMethod")) {
            String method = String.valueOf(body.get("paymentMethod")).toUpperCase(Locale.ROOT);
            if (!Set.of("CASH", "CARD", "BANK_TRANSFER").contains(method)) badRequest("Invalid payment method.");
            booking.put("paymentMethod", method);
        }
        if (body.containsKey("paymentDate")) booking.put("paymentDate", date(body.get("paymentDate"), null) == null ? null : body.get("paymentDate").toString());
        if (body.containsKey("amountPaid")) {
            double paid = number(body.get("amountPaid"), -1);
            if (paid < 0 || paid > number(booking.get("totalCost"), Double.MAX_VALUE)) badRequest("Paid amount must be between zero and booking cost.");
            booking.put("amountPaid", paid);
        }
        mongo.save(booking, "Bookings");
        return publicRecord(booking);
    }

    private Document rescheduleAdminBooking(Document existing, Map<String, Object> body) {
        ObjectId memberId = existing.getObjectId("memberId");
        Document member = memberId == null ? null : findById("members", memberId.toHexString());
        Document revised = bookingFromRequest(body, member, existing);
        Document oldProgram = programForBooking(existing);
        Document newProgram = findById("Program", revised.getObjectId("programId").toHexString());
        boolean moved = !Objects.equals(existing.getObjectId("programId"), revised.getObjectId("programId"))
                || !Objects.equals(existing.getString("startDate"), revised.getString("startDate"))
                || !Objects.equals(existing.getString("timeSlot"), revised.getString("timeSlot"));
        if (moved) reserve(newProgram, revised, existing.getObjectId("_id"));
        revised.put("_id", existing.getObjectId("_id"));
        if (memberId != null) revised.put("memberId", memberId);
        else revised.remove("memberId");
        for (String key : List.of("bookingStatus", "paymentStatus", "paymentMethod", "paymentDate", "amountPaid"))
            revised.put(key, existing.get(key));
        Query query = Query.query(Criteria.where("_id").is(existing.getObjectId("_id"))
                .and("programId").is(existing.get("programId"))
                .and("startDate").is(existing.getString("startDate"))
                .and("timeSlot").is(existing.getString("timeSlot")));
        Update update = new Update();
        revised.forEach((key, value) -> { if (!"_id".equals(key)) update.set(key, value); });
        Document saved = mongo.findAndModify(query, update, FindAndModifyOptions.options().returnNew(true),
                Document.class, "Bookings");
        if (saved == null) {
            if (moved) release(newProgram, revised);
            conflict("Booking changed while you were editing it. Refresh and try again.");
        }
        if (moved) {
            confirmReservation(newProgram, revised);
            release(oldProgram, existing);
        }
        return saved;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/bookings/{id}")
    public Map<String, String> deleteBooking(@PathVariable String id) {
        Document booking = findById("Bookings", id);
        if (!"CANCELLED".equalsIgnoreCase(booking.getString("bookingStatus")))
            release(programForBooking(booking), booking);
        mongo.remove(booking, "Bookings");
        return message("Booking deleted.");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/dashboard")
    public Map<String, Object> dashboard() {
        List<Document> members = mongo.findAll(Document.class, "members");
        List<Document> staff = mongo.findAll(Document.class, "Staff");
        List<Document> programs = mongo.findAll(Document.class, "Program");
        List<Document> bookings = mongo.findAll(Document.class, "Bookings");
        long activeMembers = members.stream().filter(m -> {
            if ("SUSPENDED".equalsIgnoreCase(m.getString("status"))) return false;
            LocalDate membershipEnd = date(m.get("membershipEndDate"), null);
            return membershipEnd == null || !LocalDate.now().isAfter(membershipEnd);
        }).count();
        long activePrograms = programs.stream()
                .filter(p -> "ACTIVE".equalsIgnoreCase(defaultValue(p.getString("status"), "ACTIVE"))).count();
        long confirmed = bookings.stream().filter(b -> "CONFIRMED".equalsIgnoreCase(b.getString("bookingStatus"))).count();
        double revenue = bookings.stream().mapToDouble(b -> {
            double paid = number(b.get("amountPaid"), 0.0);
            return paid > 0 ? paid : "PAID".equalsIgnoreCase(b.getString("paymentStatus"))
                    ? number(b.get("totalCost"), 0.0) : 0.0;
        }).sum();
        List<Map<String, Object>> recent = bookings.stream().sorted(Comparator.comparing(
                (Document d) -> d.getObjectId("_id").getTimestamp()).reversed()).limit(15).map(ManagementController::publicRecord).toList();
        return Map.of("totalMembers", members.size(), "activeMembers", activeMembers, "totalStaff", staff.size(),
                "totalTrainers", staff.stream().filter(s -> "TRAINER".equalsIgnoreCase(s.getString("position"))).count(),
                "totalPrograms", programs.size(), "activePrograms", activePrograms, "totalBookings", bookings.size(),
                "confirmedBookings", confirmed, "totalRevenue", revenue, "recentBookings", recent);
    }

    private List<Map<String, Object>> bookingsFor(ObjectId memberId) {
        return mongo.find(Query.query(Criteria.where("memberId").is(memberId)), Document.class, "Bookings")
                .stream().map(ManagementController::publicRecord).toList();
    }

    private Document bookingFromRequest(Map<String, Object> body, Document member, Document previous) {
        if (member == null && previous == null) badRequest("A booking owner is required.");
        Object programValue = body.get("programId");
        Document program = programValue != null ? findById("Program", programValue.toString())
                : mongo.findOne(Query.query(Criteria.where("name").is(body.get("program"))), Document.class, "Program");
        if (program == null || !"ACTIVE".equalsIgnoreCase(defaultValue(program.getString("status"), "ACTIVE")))
            badRequest("Choose an active program.");
        LocalDate date = date(body.get("startDate"), null);
        if (date == null || date.isBefore(LocalDate.now())) badRequest("Booking date must be today or later.");
        if (program.get("startDate") != null && date.isBefore(date(program.get("startDate"), date))
                || program.get("endDate") != null && date.isAfter(date(program.get("endDate"), date)))
            badRequest("Booking date is outside the program availability period.");
        String day = date.getDayOfWeek().name();
        String time = defaultValue(string(body.get("timeSlot")), "");
        LocalTime sessionStart = parseTime(time.split("\\s+-\\s+", 2)[0]);
        if (date.equals(LocalDate.now()) && sessionStart != null && !LocalTime.now().isBefore(sessionStart))
            badRequest("Booking time must be in the future.");
        Object rawSchedules = program.get("schedules");
        List<?> schedules = rawSchedules instanceof List<?> values ? values : List.of();
        int capacity = number(program.get("maxCapacity"), 15);
        boolean validSlot = false;
        for (Object value : schedules) {
            if (!(value instanceof Map<?, ?> slot)) continue;
            String scheduleDay = defaultValue(string(slot.get("dayOfWeek")), defaultValue(string(slot.get("day")), ""));
            String range = formatTime(slot.get("startTime")) + " - " + formatTime(slot.get("endTime"));
            if (scheduleDay.equalsIgnoreCase(day) && range.equalsIgnoreCase(time)) {
                capacity = Math.min(capacity, number(slot.get("capacity"), capacity));
                validSlot = true;
                break;
            }
        }
        if (!validSlot) {
            String legacyDay = defaultValue(program.getString("scheduleDay"), "Monday");
            String range = formatTime(program.get("startTime")) + " - " + formatTime(program.get("endTime"));
            validSlot = legacyDay.equalsIgnoreCase(day) && range.equalsIgnoreCase(time);
        }
        if (!validSlot) badRequest("Selected date and time do not match the program schedule.");
        ObjectId ownerId = member != null ? member.getObjectId("_id") : previous.getObjectId("memberId");
        if (ownerId != null) {
            Query duplicate = Query.query(new Criteria().andOperator(Criteria.where("memberId").is(ownerId),
                    new Criteria().orOperator(Criteria.where("programId").is(program.getObjectId("_id")),
                            Criteria.where("program").is(program.getString("name"))),
                    Criteria.where("startDate").is(date.toString()), Criteria.where("timeSlot").is(time),
                    Criteria.where("bookingStatus").ne("CANCELLED")));
            if (previous != null) duplicate.addCriteria(Criteria.where("_id").ne(previous.getObjectId("_id")));
            if (mongo.exists(duplicate, "Bookings")) conflict("You already have a booking for this program and time.");
        }
        int sessions = number(body.get("numberOfSessions"), 1);
        if (sessions < 1 || sessions > 100) badRequest("Session count must be between 1 and 100.");
        double cost = number(program.get("fee"), 0.0) * sessions;
        Document booking = new Document("programId", program.getObjectId("_id"))
                .append("fullName", member != null ? member.getString("fullName")
                        : defaultValue(string(body.get("fullName")), previous.getString("fullName")))
                .append("contactNumber", member != null ? member.getString("contactNumber")
                        : defaultValue(string(body.get("contactNumber")), previous.getString("contactNumber")))
                .append("membershipType", member != null ? member.getString("membershipType")
                        : defaultValue(string(body.get("membershipType")), previous.getString("membershipType")))
                .append("program", program.getString("name"))
                .append("trainer", defaultValue(program.getString("trainer"), ""))
                .append("startDate", date.toString()).append("timeSlot", time)
                .append("numberOfSessions", sessions).append("totalCost", cost)
                .append("bookingStatus", "CONFIRMED").append("paymentStatus", "PENDING")
                .append("paymentMethod", "CASH").append("paymentDate", null).append("amountPaid", 0.0);
        if (ownerId != null) booking.put("memberId", ownerId);
        if (previous != null) booking.put("_id", previous.getObjectId("_id"));
        booking.put("_computedCapacity", capacity);
        return booking;
    }

    private void reserve(Document program, Document booking, ObjectId replacingBooking) {
        int capacity = number(booking.remove("_computedCapacity"), number(program.get("maxCapacity"), 15));
        String key = slotKey(booking);
        String path = "capacityReservations." + key;
        ObjectId id = booking.getObjectId("_id") == null ? new ObjectId() : booking.getObjectId("_id");
        booking.put("_id", id);
        ObjectId memberId = booking.getObjectId("memberId");
        Query occupied = Query.query(new Criteria().andOperator(
                new Criteria().orOperator(Criteria.where("programId").is(program.getObjectId("_id")),
                        Criteria.where("program").is(program.getString("name"))),
                Criteria.where("startDate").is(booking.getString("startDate")),
                Criteria.where("timeSlot").is(booking.getString("timeSlot")),
                Criteria.where("bookingStatus").ne("CANCELLED")));
        if (replacingBooking != null) occupied.addCriteria(Criteria.where("_id").ne(replacingBooking));
        Object rawReservations = program.get("capacityReservations", new Document());
        Object slotReservations = rawReservations instanceof Document d ? d.get(key) : null;
        List<Document> reservations = new ArrayList<>();
        if (slotReservations instanceof List<?> values)
            for (Object value : values) if (value instanceof Document d) reservations.add(d);
        pruneReservations(program, key, reservations);
        long occupiedCount = mongo.count(occupied, "Bookings");
        long legacyCount = Math.max(0, occupiedCount - reservations.stream().filter(r -> r.getObjectId("bookingId") != null
                && mongo.exists(Query.query(Criteria.where("_id").is(r.getObjectId("bookingId"))), "Bookings")).count());
        if (legacyCount >= capacity) conflict("This program session is full.");
        Document item = new Document("bookingId", id)
                .append("startDate", booking.getString("startDate")).append("timeSlot", booking.getString("timeSlot"))
                .append("pending", true).append("expiresAt", new Date(System.currentTimeMillis() + 60_000));
        if (memberId != null) item.put("memberId", memberId);
        Criteria stableProgram = Criteria.where("_id").is(program.getObjectId("_id"));
        for (String field : List.of("maxCapacity", "schedules", "status", "startDate", "endDate",
                "scheduleDay", "startTime", "endTime", "fee", "name", "trainer", "trainerId"))
            stableProgram.and(field).is(program.get(field));
        List<Criteria> updateCriteria = new ArrayList<>();
        updateCriteria.add(stableProgram);
        if (memberId != null) updateCriteria.add(new Criteria().orOperator(Criteria.where(path).exists(false),
                Criteria.where(path).not().elemMatch(Criteria.where("memberId").is(memberId))));
        updateCriteria.add(Criteria.where("$expr").is(new Document("$lt", List.of(
                new Document("$size", new Document("$ifNull", List.of("$" + path, List.of()))), capacity - legacyCount))));
        Query updateQuery = new Query(new Criteria().andOperator(updateCriteria.toArray(Criteria[]::new)));
        Update update = new Update().addToSet(path, item);
        if (mongo.updateFirst(updateQuery, update, "Program").getModifiedCount() == 0) {
            if (replacingBooking != null && replacingBooking.equals(id)
                    && reservations.stream().anyMatch(r -> id.equals(r.getObjectId("bookingId")))) return;
            conflict("This program session is full or you already booked it.");
        }
    }

    private void release(Document program, Document booking) {
        if (program == null || booking.getObjectId("_id") == null) return;
        String path = "capacityReservations." + slotKey(booking);
        mongo.updateFirst(Query.query(Criteria.where("_id").is(program.getObjectId("_id"))),
                new Update().pull(path, Query.query(Criteria.where("bookingId").is(booking.getObjectId("_id"))).getQueryObject()), "Program");
    }

    private void confirmReservation(Document program, Document booking) {
        if (program == null || booking.getObjectId("_id") == null) return;
        String path = "capacityReservations." + slotKey(booking);
        Query query = Query.query(Criteria.where("_id").is(program.getObjectId("_id"))
                .and(path + ".bookingId").is(booking.getObjectId("_id")));
        mongo.updateFirst(query, new Update().set(path + ".$.pending", false).unset(path + ".$.expiresAt"), "Program");
    }

    private void pruneReservations(Document program, String key, List<Document> reservations) {
        if (reservations.isEmpty()) return;
        String path = "capacityReservations." + key;
        for (Document reservation : List.copyOf(reservations)) {
            ObjectId bookingId = reservation.getObjectId("bookingId");
            Document current = bookingId == null ? null : mongo.findById(bookingId, Document.class, "Bookings");
            boolean expiredPending = Boolean.TRUE.equals(reservation.getBoolean("pending"))
                    && reservation.getDate("expiresAt") != null
                    && reservation.getDate("expiresAt").before(new Date());
            boolean stale = current == null || "CANCELLED".equalsIgnoreCase(current.getString("bookingStatus"))
                    || !Objects.equals(current.getString("startDate"), reservation.getString("startDate"))
                    || !Objects.equals(current.getString("timeSlot"), reservation.getString("timeSlot"));
            if (expiredPending || stale) {
                mongo.updateFirst(Query.query(Criteria.where("_id").is(program.getObjectId("_id"))),
                        new Update().pull(path, new Document("bookingId", bookingId)), "Program");
                reservations.remove(reservation);
            }
        }
    }

    private static String slotKey(Document booking) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest((booking.getString("startDate") + "\n" + booking.getString("timeSlot"))
                            .getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private void saveMembershipFromMember(Document member) {
        Document d = new Document("memberId", member.getObjectId("_id"))
                .append("membershipType", member.getString("membershipType"))
                .append("startDate", member.get("membershipStartDate"))
                .append("endDate", member.get("membershipEndDate"))
                .append("price", member.get("membershipPrice"))
                .append("status", member.get("status"));
        mongo.insert(d, "memberships");
    }

    private static boolean hasCapacityReservations(Object value) {
        if (!(value instanceof Map<?, ?> slots)) return false;
        return slots.values().stream().anyMatch(slot -> slot instanceof List<?> list && !list.isEmpty());
    }

    private void synchronizeCurrentMembership(Document member) {
        ObjectId memberId = member.getObjectId("_id");
        List<Document> history = mongo.find(Query.query(Criteria.where("memberId").is(memberId))
                .with(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "endDate")),
                Document.class, "memberships");
        Document current = history.isEmpty() ? null : history.get(0);
        if (current == null) {
            saveMembershipFromMember(member);
            return;
        }
        current.put("membershipType", defaultValue(member.getString("membershipType"), "MONTHLY"));
        current.put("startDate", member.get("membershipStartDate"));
        current.put("endDate", member.get("membershipEndDate"));
        current.put("price", member.get("membershipPrice"));
        current.put("status", member.get("status"));
        mongo.save(current, "memberships");
    }

    private static void validateProgram(Document d) {
        if (blank(d.getString("name"))) badRequest("Program name is required.");
        if (number(d.get("fee"), -1) < 0 || number(d.get("maxCapacity"), 0) < 1) badRequest("Fee and capacity must be valid.");
        LocalDate start = date(d.get("startDate"), null), end = date(d.get("endDate"), null);
        if (start != null && end != null && end.isBefore(start)) badRequest("Program end date must not precede its start date.");
        Object schedules = d.get("schedules");
        if (schedules instanceof List<?> list && !list.isEmpty()) {
            List<String[]> slots = new ArrayList<>();
            for (Object value : list) {
                if (!(value instanceof Map<?, ?>)) {
                    badRequest("Program schedules must be valid objects.");
                    return;
                }
                Document slot = value instanceof Document doc ? doc : new Document((Map<String, Object>) value);
                DayOfWeek day;
                try { day = DayOfWeek.valueOf(defaultValue(firstNonBlank(string(slot.get("dayOfWeek")), string(slot.get("day"))), "").toUpperCase(Locale.ROOT)); }
                catch (IllegalArgumentException ex) { badRequest("Invalid program schedule day."); return; }
                if (number(slot.get("capacity"), 0) < 1) badRequest("Schedule capacity must be positive.");
                LocalTime startTime = parseTime(slot.get("startTime")), endTime = parseTime(slot.get("endTime"));
                if (startTime == null || endTime == null || !startTime.isBefore(endTime)) badRequest("Schedule times must be valid and end after start.");
                slots.add(new String[]{day.name(), startTime.toString(), endTime.toString()});
            }
            for (int i = 0; i < slots.size(); i++) for (int j = i + 1; j < slots.size(); j++) {
                String[] a = slots.get(i), b = slots.get(j);
                if (a[0].equals(b[0])
                        && LocalTime.parse(a[1]).isBefore(LocalTime.parse(b[2]))
                        && LocalTime.parse(b[1]).isBefore(LocalTime.parse(a[2])))
                    badRequest("Program schedule slots cannot overlap.");
            }
        } else {
            try { DayOfWeek.valueOf(defaultValue(d.getString("scheduleDay"), "Monday").toUpperCase(Locale.ROOT)); }
            catch (IllegalArgumentException ex) { badRequest("Invalid program schedule day."); }
            LocalTime startTime = parseTime(d.get("startTime")), endTime = parseTime(d.get("endTime"));
            if (startTime == null || endTime == null || !startTime.isBefore(endTime))
                badRequest("Schedule times must be valid and end after start.");
        }
    }

    private static int validateExistingBookingSchedule(Document program, Document booking) {
        LocalDate date = date(booking.get("startDate"), null);
        if (date == null || date.isBefore(LocalDate.now())) badRequest("Booking date must be today or later.");
        String slot = booking.getString("timeSlot");
        int capacity = number(program.get("maxCapacity"), 15);
        Object raw = program.get("schedules");
        boolean valid = false;
        if (raw instanceof List<?> schedules) for (Object value : schedules) {
            if (!(value instanceof Map<?, ?> schedule)) continue;
            String day = defaultValue(firstNonBlank(string(schedule.get("dayOfWeek")), string(schedule.get("day"))), "");
            String range = formatTime(schedule.get("startTime")) + " - " + formatTime(schedule.get("endTime"));
            if (day.equalsIgnoreCase(date.getDayOfWeek().name()) && range.equalsIgnoreCase(slot)) {
                valid = true;
                capacity = Math.min(capacity, number(schedule.get("capacity"), capacity));
            }
        }
        if (!valid) {
            String day = defaultValue(program.getString("scheduleDay"), "Monday");
            String range = formatTime(program.get("startTime")) + " - " + formatTime(program.get("endTime"));
            valid = day.equalsIgnoreCase(date.getDayOfWeek().name()) && range.equalsIgnoreCase(slot);
        }
        if (!valid) badRequest("Booking does not match the program schedule.");
        return capacity;
    }

    private static LocalTime parseTime(Object value) {
        if (value == null) return null;
        String text = value.toString().trim();
        for (DateTimeFormatter formatter : List.of(DateTimeFormatter.ofPattern("h:mm a", Locale.US),
                DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT))) {
            try { return LocalTime.parse(text, formatter); } catch (DateTimeParseException ignored) { }
        }
        return null;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) if (!blank(value)) return value;
        return null;
    }

    private Document findById(String collection, String id) {
        if (id == null || !ObjectId.isValid(id)) notFound();
        Document d = mongo.findById(new ObjectId(id), Document.class, collection);
        if (d == null) notFound();
        return d;
    }

    private static Map<String, Object> publicRecord(Document doc) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : doc.entrySet()) {
            if ("_id".equals(e.getKey())) result.put("id", String.valueOf(e.getValue()));
            else if (!e.getKey().startsWith("capacityReservations")) result.put(e.getKey(), encode(e.getValue()));
        }
        if (doc.get("trainerId") instanceof ObjectId id) result.put("trainerId", id.toHexString());
        if (doc.get("memberId") instanceof ObjectId id) result.put("memberId", id.toHexString());
        if (doc.get("programId") instanceof ObjectId id) result.put("programId", id.toHexString());
        if (doc.get("loginId") instanceof ObjectId id) result.put("loginId", id.toHexString());
        return result;
    }

    private static Map<String, Object> publicProgram(Document program) {
        Map<String, Object> result = publicRecord(program);
        if (!program.containsKey("startDate")) result.put("startDate", null);
        if (!program.containsKey("endDate")) result.put("endDate", null);
        Object rawSchedules = program.get("schedules");
        if (!(rawSchedules instanceof List<?> schedules) || schedules.isEmpty()) {
            Map<String, Object> legacySchedule = new LinkedHashMap<>();
            legacySchedule.put("dayOfWeek", defaultValue(program.getString("scheduleDay"), "Monday"));
            legacySchedule.put("startTime", formatTime(program.get("startTime")));
            legacySchedule.put("endTime", formatTime(program.get("endTime")));
            legacySchedule.put("capacity", number(program.get("maxCapacity"), 15));
            result.put("schedules", List.of(legacySchedule));
        }
        return result;
    }

    private static Object encode(Object value) {
        if (value instanceof ObjectId id) return id.toHexString();
        if (value instanceof Document d) return publicRecord(d);
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((k, v) -> result.put(String.valueOf(k), encode(v)));
            return result;
        }
        if (value instanceof Iterable<?> values) {
            List<Object> result = new ArrayList<>();
            values.forEach(v -> result.add(encode(v)));
            return result;
        }
        if (value != null && value.getClass().isArray()) {
            List<Object> result = new ArrayList<>();
            for (int i = 0; i < Array.getLength(value); i++) result.add(encode(Array.get(value, i)));
            return result;
        }
        return value;
    }

    private static Document record(Map<String, Object> body) {
        Document d = new Document();
        body.forEach((key, value) -> {
            if (Set.of("id", "_id", "memberId", "programId", "trainerId", "loginId").contains(key)) {
                if (value != null && !value.toString().isBlank()) {
                    if (!ObjectId.isValid(value.toString())) badRequest("Invalid identifier.");
                    d.put(switch (key) { case "id", "_id" -> "_id"; default -> key; }, new ObjectId(value.toString()));
                }
            } else if (!Set.of("password", "passwordHash", "salt", "capacityReservations", "_computedCapacity").contains(key)) {
                d.put(key, value);
            }
        });
        return d;
    }

    private static ObjectId currentMember(ApiIdentity identity) {
        if (identity == null || !ObjectId.isValid(identity.memberId())) notFound();
        return new ObjectId(identity.memberId());
    }
    private static Map<String, String> message(String value) { return Map.of("message", value); }
    private static String formatTime(Object value) { return value == null ? "" : value.toString().trim(); }
    private static LocalDate date(Object value, LocalDate fallback) {
        if (value == null || value.toString().isBlank()) return fallback;
        try { return LocalDate.parse(value.toString()); } catch (DateTimeParseException e) { badRequest("Date must use YYYY-MM-DD format."); return fallback; }
    }
    private static LocalDate membershipEnd(LocalDate start, String type) {
        return switch (type) { case "QUARTERLY" -> start.plusMonths(3); case "ANNUAL" -> start.plusYears(1); default -> start.plusMonths(1); };
    }
    private static double membershipPrice(String type) {
        return switch (type) { case "QUARTERLY" -> 13500; case "ANNUAL" -> 48000; default -> 5000; };
    }
    private static int number(Object value, int fallback) { return value instanceof Number n ? n.intValue() : fallback; }
    private static double number(Object value, double fallback) { return value instanceof Number n ? n.doubleValue() : fallback; }
    private static String string(Object value) { return value == null ? null : value.toString(); }
    private static String defaultValue(String value, String fallback) { return blank(value) ? fallback : value.trim(); }
    private static boolean blank(String value) { return value == null || value.isBlank(); }
    private static void badRequest(String message) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static void conflict(String message) { throw new ResponseStatusException(HttpStatus.CONFLICT, message); }
    private static void notFound() { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found."); }
}
