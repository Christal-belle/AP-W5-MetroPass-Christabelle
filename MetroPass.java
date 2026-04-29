import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

//MAIN
public class MetroPass {
    public static void main(String[] args) {

    LocalDate today = LocalDate.now();

    // Weekly (BELUM expired untuk EARLY renewal)
    WeeklyPass weeklyEarly = new WeeklyPass(
            "W001", "Belle",
            today.minusDays(3), 0,
            today.plusDays(4)
    );

    // Weekly (SUDAH expired untuk LATE renewal)
    WeeklyPass weeklyLate = new WeeklyPass(
            "W002", "Anna",
            today.minusDays(14), 0,
            today.minusDays(7)
    );

    // Monthly (expired → LATE renewal)
    MonthlyPass monthly = new MonthlyPass(
            "M001", "Kim",
            today.minusDays(40), 0,
            today.minusDays(10),
            0
    );

    // Student Monthly (belum expired → EARLY renewal)
    StudentMonthlyPass student = new StudentMonthlyPass(
            "S001", "Hari",
            today.minusDays(5), 0,
            today.plusDays(20),
            "ST123", 0
    );

    // PayPerRide
    PayPerRidePass payPerRide = new PayPerRidePass(
            "P001", "Tatang",
            today, 0,
            800
    );

    // Tourist (rides masih ada)
    TouristRidePack touristNotEmpty = new TouristRidePack(
        "T001", "Zuha",
        today, 0,
        5,
        0
    );

    // Tourist (untuk dihabiskan rides-nya)
   TouristRidePack touristEmpty = new TouristRidePack(
        "T002", "Luna",
        today, 0,
        3,
        0
    );


    // PRINT INITIAL STATE

    System.out.println("=== INITIAL PASSES ===");
    printPass(weeklyEarly);
    printPass(weeklyLate);
    printPass(monthly);
    printPass(student);
    printPass(payPerRide);
    printPass(touristNotEmpty);
    printPass(touristEmpty);

    // TRIGGER NoRidesLeftException

    System.out.println("\n=== USING RIDES (Tourist T002) ===");

    try {
        for (int i = 0; i < 5; i++) {
            touristEmpty.ride();
        }
    } catch (NoRidesLeftException e) {
        System.out.println("Tourist pack exhausted as expected.");
    }

    //RENEWALS

    System.out.println("\n--- RENEWALS --");

    printPass(weeklyEarly.renew(today));
    printPass(student.renew(today));

    printPass(weeklyLate.renew(today));
    printPass(monthly.renew(today));

    printPass(payPerRide.renew(today));

    // Tourist renewal (rides belum habis)
    printPass(touristNotEmpty.renew(today));

    // Tourist renewal (rides sudah habis)
    printPass(touristEmpty.renew(today));
}


// SIMPLE PRINT METHOD

private static void printPass(Pass pass) {
    System.out.println(
            pass.getId() + " | " +
            pass.getOwnerName() + " | " +
            pass.getClass().getSimpleName() + " | " +
            pass.priceInCents() + " cents"
    );
}
}

//EXCEPTION
class NoRidesLeftException extends Exception {}

//PASS
class Pass {
    private final String id;
    private final String ownerName;
    private final LocalDate createdOn;
    private final int renewalCount;

    protected Pass(String id, String ownerName, 
               LocalDate createdOn, int renewalCount) {

    if (id == null || id.trim().isEmpty()) {
        throw new IllegalArgumentException("id cannot be null or empty");
    }
    if (ownerName == null || ownerName.trim().isEmpty()) {
        throw new IllegalArgumentException("Owner name cannot be null or empty");
    }
    if (createdOn == null) {
        throw new IllegalArgumentException("Created on cannot be null");
    }
    if (renewalCount < 0) {
        throw new IllegalArgumentException("Renewal count cannot be negative");
    }

    this.id = id;
    this.ownerName = ownerName;
    this.createdOn = createdOn;
    this.renewalCount = renewalCount;
    }

    public String getId() {
        return id; }

    public String getOwnerName() {
        return ownerName; }

    public LocalDate getCreatedOn() {
        return createdOn; }

    public int getRenewalCount() {
        return renewalCount; }

//PRICE
public final long priceInCents() {
        long base = basePriceInCents();
        long afterDiscount = base - discountInCents(base);
        long afterPenalty = afterDiscount + penaltyInCents(); 
        long afterTax = afterPenalty + taxInCents(afterPenalty);
        return Math.max(afterTax, 0);
    }

protected long basePriceInCents() {
    return 0; 
    }
protected long discountInCents(long base) {
    return 0;
    }
protected long penaltyInCents() {
    return 0;
    }
protected long taxInCents(long subtotal) {
    return 0;
    }

//RENEWAL
public Pass renew(LocalDate renewalDate) {
        throw new UnsupportedOperationException(
                "renew not implemented for this pass type");
    }

    protected String nextRenewalId() {
        return id + "-R" + (renewalCount + 1);
    }

    protected int nextRenewalCount() {
        return renewalCount + 1;
    }

}

//TIME BASED PASS
class TimeBasedPass extends Pass {

    private final LocalDate startDate;
    private final LocalDate endDate;

    protected TimeBasedPass(String id, String ownerName,
                            LocalDate createdOn, int renewalCount,
                            LocalDate startDate) {

        super(id, ownerName, createdOn, renewalCount);

        this.startDate = startDate;
        this.endDate = startDate.plusDays(durationDays() - 1);
    }

    public final boolean isActiveOn(LocalDate date) {
        return !(date.isBefore(startDate) || date.isAfter(endDate));
    }

    protected int durationDays() { 
        return 0; 
    }

    protected long computeLatePenalty(LocalDate renewalDate) {
        if (!renewalDate.isAfter(endDate)) return 0;
        
        long daysLate = ChronoUnit.DAYS.between(endDate, renewalDate);
        return lateRenewalPenaltyInCents(daysLate);
    }

    protected long lateRenewalPenaltyInCents(long daysLate) { return 0; }

    protected LocalDate getEndDate() { 
        return endDate; 
    }
}

//WEEKLY
class WeeklyPass extends TimeBasedPass {

     public WeeklyPass(String id, String ownerName,
                      LocalDate createdOn, int renewalCount,
                      LocalDate startDate) {
        super(id, ownerName, createdOn, renewalCount, startDate);
    }

     @Override
    protected int durationDays() { return 7; }

     @Override
    protected long basePriceInCents() { return 12000; }

     @Override
    public Pass renew(LocalDate renewalDate) {
        return new WeeklyPass(
                nextRenewalId(),
                getOwnerName(),
                renewalDate,
                nextRenewalCount(),
                renewalDate
        );
    }
}
//MONTHLY PASS
class MonthlyPass extends TimeBasedPass {
    private final long latePenalty;

    public MonthlyPass(String id, String ownerName,
        LocalDate createdOn, int renewalCount,
        LocalDate startDate,
        long latePenalty) {

    super(id, ownerName, createdOn, renewalCount, startDate);
    this.latePenalty = latePenalty;
}

    @Override
    protected int durationDays() { 
        return 30; 
    }

    @Override
    protected long basePriceInCents() { 
        return 40000; 
    }

    @Override 
    protected long penaltyInCents() { 
        return latePenalty; }
    
    @Override 
    protected long lateRenewalPenaltyInCents(long daysLate) {
        if (daysLate <= 3) return 0;
        return Math.min((daysLate - 3) * 500, 10000);
    }

    @Override 
    public Pass renew(LocalDate d) {
        return new MonthlyPass(nextRenewalId(), getOwnerName(), d, nextRenewalCount(), d, computeLatePenalty(d));
    }
}

//STUDENT MONTHLY 
class StudentMonthlyPass extends MonthlyPass {
    private final String studentId;

    public StudentMonthlyPass(String id, String ownerName, LocalDate createdOn, 
                              int renewalCount, LocalDate startDate, String studentId, long penalty) {
        super(id, ownerName, createdOn, renewalCount, startDate, penalty);

        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Student ID cannot be null or empty");
        }

        this.studentId = studentId;
    }

    @Override
    protected long discountInCents(long base) {
        return (base * 25) / 100; // Diskon 25%
    }

    @Override protected long lateRenewalPenaltyInCents(long daysLate) {
        if (daysLate <= 1) return 0;
        return Math.min((daysLate - 1) * 800, 12000);
    }

    @Override
    public Pass renew(LocalDate renewalDate) {
        return new StudentMonthlyPass(
            nextRenewalId(), 
            getOwnerName(), 
            renewalDate, 
            nextRenewalCount(), 
            renewalDate, 
            this.studentId, 
            computeLatePenalty(renewalDate)
        );
    }
}

//USAGE BASED
class UsageBasedPass extends Pass {
    private int ridesRemaining;

    protected UsageBasedPass(String id, String ownerName, LocalDate createdOn, 
                             int renewalCount, int rides) {

        super(id, ownerName, createdOn, renewalCount); 
        if (rides < 0)
            throw new IllegalArgumentException("Invalid rides");
        
        this.ridesRemaining = rides;
    }

    public final void ride() throws NoRidesLeftException {
        if (ridesRemaining == 0)
            throw new NoRidesLeftException();
        ridesRemaining--;
    }

    protected int getRidesRemaining() { 
        return ridesRemaining; 
    }
}

//PAY PER RIDE
class PayPerRidePass extends UsageBasedPass {

    private final long initialBalance;

    public PayPerRidePass(String id, String ownerName,
                          LocalDate createdOn, int renewalCount,
                          long initialBalance) {

        super(id, ownerName, createdOn, renewalCount,
                (int)(initialBalance / 250));

        if (initialBalance < 0)
            throw new IllegalArgumentException("Invalid balance");

        this.initialBalance = initialBalance;
    }

    @Override
    protected long basePriceInCents() { return initialBalance; }

    @Override
    protected long penaltyInCents() {
        if (initialBalance < 1000) return 300;
        return 0;
    }

    @Override
    public Pass renew(LocalDate renewalDate) {
    long remainingCents = (long) getRidesRemaining() * 250;
    long newBalance = remainingCents + 5000;
    return new PayPerRidePass(
            nextRenewalId(),      
            getOwnerName(),     
            renewalDate,         
            nextRenewalCount(), 
            newBalance            
    );
    }
}

// TOURIST RIDE
class TouristRidePack extends UsageBasedPass {

    private final long renewalPenalty;

    public TouristRidePack(String id, String ownerName,
                           LocalDate createdOn,
                           int renewalCount, int rides,
                           long renewalPenalty) {

        super(id, ownerName, createdOn, renewalCount, rides);
        this.renewalPenalty = renewalPenalty;
    }

    @Override
    protected long basePriceInCents() { return 18000; }

    @Override
    protected long discountInCents(long base) {
        DayOfWeek day = getCreatedOn().getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY)
            return 2000;
        return 0;
    }

    @Override
    protected long penaltyInCents() {
        return renewalPenalty;
    }

    @Override
    public Pass renew(LocalDate renewalDate) {
        long penalty = (getRidesRemaining() > 0) ? 5000 : 0;

        return new TouristRidePack(
                nextRenewalId(),
                getOwnerName(),
                renewalDate,
                nextRenewalCount(),
                10,
                penalty
    );
}
}