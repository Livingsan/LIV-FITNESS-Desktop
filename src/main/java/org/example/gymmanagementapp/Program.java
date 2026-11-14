package org.example.gymmanagementapp;


public class Program {

    private String id;
    private String name;
    private String description;
    private String trainerId; // Stable reference to Staff member
    private String trainer;     // Trainer Name
    private int durationDays;
    private double fee;         // Represents Cost Per Session
    private int maxCapacity;    // Maximum Capacity (e.g. 15)
    private String status;      // ACTIVE or INACTIVE
    private String scheduleDay; // e.g. Monday (backward-compat single schedule)
    private String startTime;   // e.g. 06:00 PM (backward-compat single schedule)
    private String endTime;     // e.g. 07:00 PM (backward-compat single schedule)
    private java.time.LocalDate startDate; // Start date of availability period
    private java.time.LocalDate endDate;   // End date of availability period
    private java.util.List<ProgramSchedule> schedules = new java.util.ArrayList<>();

    public Program() {
        this.status = "ACTIVE";
        this.maxCapacity = 15;
        this.durationDays = 30;
        this.scheduleDay = "Monday";
        this.startTime = "06:00 PM";
        this.endTime = "07:00 PM";
        this.startDate = java.time.LocalDate.now();
        this.endDate = java.time.LocalDate.now().plusDays(30);
        this.schedules = new java.util.ArrayList<>();
        this.schedules.add(new ProgramSchedule("Monday", "06:00 PM", "07:00 PM", 15));
    }

    public Program(String id, String name, String description, String trainerId, String trainer,
                   int durationDays, double fee, int maxCapacity, String status,
                   String scheduleDay, String startTime, String endTime) {
        this(id, name, description, trainerId, trainer, durationDays, fee, maxCapacity, status, scheduleDay, startTime, endTime, null, null, null);
    }

    public Program(String id, String name, String description, String trainerId, String trainer,
                   int durationDays, double fee, int maxCapacity, String status,
                   String scheduleDay, String startTime, String endTime,
                   java.util.List<ProgramSchedule> schedules) {
        this(id, name, description, trainerId, trainer, durationDays, fee, maxCapacity, status, scheduleDay, startTime, endTime, null, null, schedules);
    }

    public Program(String id, String name, String description, String trainerId, String trainer,
                   int durationDays, double fee, int maxCapacity, String status,
                   String scheduleDay, String startTime, String endTime,
                   java.time.LocalDate startDate, java.time.LocalDate endDate,
                   java.util.List<ProgramSchedule> schedules) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.trainerId = trainerId;
        this.trainer = trainer;
        this.durationDays = durationDays;
        this.fee = fee;
        this.maxCapacity = maxCapacity > 0 ? maxCapacity : 15;
        this.status = status != null ? status.toUpperCase() : "ACTIVE";
        this.scheduleDay = scheduleDay != null ? scheduleDay : "Monday";
        this.startTime = startTime != null ? startTime : "06:00 PM";
        this.endTime = endTime != null ? endTime : "07:00 PM";
        this.startDate = startDate;
        this.endDate = endDate;
        this.schedules = new java.util.ArrayList<>();
        if (schedules != null && !schedules.isEmpty()) {
            this.schedules.addAll(schedules);
        } else {
            this.schedules.add(new ProgramSchedule(this.scheduleDay, this.startTime, this.endTime, this.maxCapacity));
        }
    }

    // Backward-compatible constructor (from DB)
    public Program(String id, String name, String trainer, int durationDays, double fee) {
        this(id, name, "", null, trainer, durationDays, fee, 15, "ACTIVE", "Monday", "06:00 PM", "07:00 PM");
    }

    // Backward-compatible constructor (for new Program)
    public Program(String name, String trainer, int durationDays, double fee) {
        this(null, name, "", null, trainer, durationDays, fee, 15, "ACTIVE", "Monday", "06:00 PM", "07:00 PM");
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getIdHex() {
        if (id == null) return "";
        String hex = id;
        return hex.length() > 8 ? hex.substring(hex.length() - 8).toUpperCase() : hex.toUpperCase();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description != null ? description : "";
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTrainerId() {
        return trainerId;
    }

    public void setTrainerId(String trainerId) {
        this.trainerId = trainerId;
    }

    public String getTrainer() {
        return trainer;
    }

    public void setTrainer(String trainer) {
        this.trainer = trainer;
    }

    public int getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(int durationDays) {
        this.durationDays = durationDays;
    }

    public double getFee() {
        return fee;
    }

    public void setFee(double fee) {
        this.fee = fee;
    }

    // Alias matching the important cost rule: Cost Per Session
    public double getCostPerSession() {
        return fee;
    }

    public void setCostPerSession(double costPerSession) {
        this.fee = costPerSession;
    }

    public int getMaxCapacity() {
        return maxCapacity > 0 ? maxCapacity : 15;
    }

    public void setMaxCapacity(int maxCapacity) {
        this.maxCapacity = maxCapacity;
    }

    public String getStatus() {
        return status != null ? status.toUpperCase() : "ACTIVE";
    }

    public void setStatus(String status) {
        this.status = status != null ? status.toUpperCase() : "ACTIVE";
    }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(status);
    }

    public String getScheduleDay() {
        return scheduleDay != null ? scheduleDay : "Monday";
    }

    public void setScheduleDay(String scheduleDay) {
        this.scheduleDay = scheduleDay;
    }

    public String getStartTime() {
        return startTime != null ? startTime : "06:00 PM";
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime != null ? endTime : "07:00 PM";
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public java.util.List<ProgramSchedule> getSchedules() {
        if (schedules == null || schedules.isEmpty()) {
            schedules = new java.util.ArrayList<>();
            schedules.add(new ProgramSchedule(getScheduleDay(), getStartTime(), getEndTime(), getMaxCapacity()));
        }
        return schedules;
    }

    public void setSchedules(java.util.List<ProgramSchedule> newSchedules) {
        this.schedules = new java.util.ArrayList<>();
        if (newSchedules != null && !newSchedules.isEmpty()) {
            this.schedules.addAll(newSchedules);
            // Sync primary legacy fields with the first slot
            ProgramSchedule first = this.schedules.get(0);
            this.scheduleDay = first.getDayOfWeek();
            this.startTime = first.getStartTime();
            this.endTime = first.getEndTime();
        }
    }

    public void addSchedule(ProgramSchedule schedule) {
        if (schedule != null) {
            if (this.schedules == null) this.schedules = new java.util.ArrayList<>();
            this.schedules.add(schedule);
            if (this.schedules.size() == 1) {
                this.scheduleDay = schedule.getDayOfWeek();
                this.startTime = schedule.getStartTime();
                this.endTime = schedule.getEndTime();
            }
        }
    }

    public java.util.List<ProgramSchedule> getSchedulesForDay(String dayName) {
        java.util.List<ProgramSchedule> matching = new java.util.ArrayList<>();
        if (dayName == null || dayName.isBlank()) return matching;
        for (ProgramSchedule ps : getSchedules()) {
            if (matchesDayOfWeek(ps.getDayOfWeek(), dayName)) {
                matching.add(ps);
            }
        }
        return matching;
    }

    /**
     * Matches full, abbreviated, and legacy comma-separated weekday values.
     * Older records stored several weekdays in one scheduleDay string; treating
     * that value as one literal day made their valid dates appear without any
     * corresponding time slots on the booking form.
     */
    public static boolean matchesDayOfWeek(String storedDay, String requestedDay) {
        if (storedDay == null || requestedDay == null) return false;
        String requested = requestedDay.trim().toUpperCase(java.util.Locale.ENGLISH);
        for (String value : storedDay.split("[,;/\\s]+")) {
            String candidate = value.trim().toUpperCase(java.util.Locale.ENGLISH);
            if (!candidate.isEmpty() && (candidate.equals(requested)
                    || (candidate.length() >= 3 && requested.startsWith(candidate))
                    || (requested.length() >= 3 && candidate.startsWith(requested)))) {
                return true;
            }
        }
        return false;
    }

    public java.time.LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(java.time.LocalDate startDate) {
        this.startDate = startDate;
    }

    public java.time.LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(java.time.LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getDateRangeDisplay() {
        if (startDate != null && endDate != null) {
            return startDate + " to " + endDate;
        } else if (startDate != null) {
            return "From " + startDate;
        } else if (endDate != null) {
            return "Until " + endDate;
        }
        return "Ongoing";
    }

    public String getSchedule() {
        java.util.List<ProgramSchedule> list = getSchedules();
        if (list.size() == 1) {
            ProgramSchedule ps = list.get(0);
            return ps.getDayOfWeek() + " (" + ps.getTimeRange() + ")";
        }
        return formatSchedules("; ");
    }

    /**
     * Human-readable weekly schedule for table cells. Slots are grouped by
     * weekday so multiple sessions on the same day cannot be mistaken for one.
     * Also clearly displays the offering's schedule start and end dates.
     */
    public String getScheduleDisplay() {
        String baseSchedule = formatSchedules("\n");
        if (startDate != null && endDate != null) {
            return baseSchedule + "\n(" + startDate + " to " + endDate + ")";
        } else if (startDate != null) {
            return baseSchedule + "\n(From " + startDate + ")";
        } else if (endDate != null) {
            return baseSchedule + "\n(Until " + endDate + ")";
        }
        return baseSchedule;
    }

    private String formatSchedules(String daySeparator) {
        java.util.List<ProgramSchedule> list = getSchedules();
        if (list.isEmpty()) {
            return getScheduleDay() + " (" + getStartTime() + " - " + getEndTime() + ")";
        }
        java.util.Map<String, java.util.List<String>> slotsByDay = new java.util.LinkedHashMap<>();
        for (ProgramSchedule ps : list) {
            slotsByDay.computeIfAbsent(ps.getDayOfWeek(), ignored -> new java.util.ArrayList<>())
                    .add(ps.getTimeRange());
        }
        StringBuilder sb = new StringBuilder();
        for (java.util.Map.Entry<String, java.util.List<String>> entry : slotsByDay.entrySet()) {
            if (!sb.isEmpty()) sb.append(daySeparator);
            sb.append(entry.getKey()).append(": ")
                    .append(String.join(", ", entry.getValue()));
        }
        return sb.toString();
    }

    /**
     * Calculates upcoming calendar dates (from today up to daysAhead) that match this program's
     * weekly schedule days AND fall within the offering's start and end dates (inclusive).
     */
    public java.util.List<java.time.LocalDate> getUpcomingDates(int daysAhead) {
        java.util.List<java.time.LocalDate> dates = new java.util.ArrayList<>();
        if (daysAhead <= 0) daysAhead = 30;

        java.util.Set<java.time.DayOfWeek> targetDays = new java.util.HashSet<>();
        for (ProgramSchedule ps : getSchedules()) {
            for (java.time.DayOfWeek dow : java.time.DayOfWeek.values()) {
                if (matchesDayOfWeek(ps.getDayOfWeek(), dow.name())) {
                    targetDays.add(dow);
                }
            }
        }

        // Fallback to legacy scheduleDay if no targetDays resolved
        if (targetDays.isEmpty()) {
            String rawDays = getScheduleDay();
            if (rawDays != null && !rawDays.isBlank()) {
                String[] tokens = rawDays.split("[,;/\\s]+");
                for (String token : tokens) {
                    token = token.trim().toUpperCase(java.util.Locale.ENGLISH);
                    for (java.time.DayOfWeek dow : java.time.DayOfWeek.values()) {
                        if (dow.name().equals(token) || (token.length() >= 3 && dow.name().startsWith(token))) {
                            targetDays.add(dow);
                        }
                    }
                }
            }
        }

        if (targetDays.isEmpty()) {
            targetDays.add(java.time.DayOfWeek.MONDAY);
        }

        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.LocalDate windowEnd = today.plusDays(daysAhead);

        // Effective date bounds considering offering's availability period
        java.time.LocalDate effectiveStart = (startDate != null && startDate.isAfter(today)) ? startDate : today;
        java.time.LocalDate effectiveEnd = (endDate != null && endDate.isBefore(windowEnd)) ? endDate : windowEnd;

        if (effectiveStart.isAfter(effectiveEnd)) {
            return dates; // Offering not active within the window
        }

        for (java.time.LocalDate d = effectiveStart; !d.isAfter(effectiveEnd); d = d.plusDays(1)) {
            if (targetDays.contains(d.getDayOfWeek())) {
                dates.add(d);
            }
        }
        return dates;
    }

    public java.util.List<java.time.LocalDate> getUpcomingDates() {
        return getUpcomingDates(30);
    }

    @Override
    public String toString() {
        return name + " (" + trainer + ")";
    }
}
