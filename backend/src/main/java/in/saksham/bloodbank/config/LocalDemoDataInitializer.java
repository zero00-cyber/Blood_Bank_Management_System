package in.saksham.bloodbank.config;

import java.util.EnumMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import in.saksham.bloodbank.domain.Account;
import in.saksham.bloodbank.domain.AccountRole;
import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.domain.BloodComponent;
import in.saksham.bloodbank.domain.ComponentInventoryItem;
import in.saksham.bloodbank.domain.BloodRequest;
import in.saksham.bloodbank.domain.DonorAvailability;
import in.saksham.bloodbank.domain.DemoScenarioFlag;
import in.saksham.bloodbank.domain.DonorProfile;
import in.saksham.bloodbank.domain.InventoryItem;
import in.saksham.bloodbank.domain.RequestStatus;
import in.saksham.bloodbank.domain.UserProfile;
import in.saksham.bloodbank.domain.UserType;
import in.saksham.bloodbank.repository.AccountRepository;
import in.saksham.bloodbank.repository.BloodRequestRepository;
import in.saksham.bloodbank.repository.DonorProfileRepository;
import in.saksham.bloodbank.repository.InventoryItemRepository;
import in.saksham.bloodbank.repository.ComponentInventoryItemRepository;
import in.saksham.bloodbank.repository.DemoScenarioFlagRepository;
import in.saksham.bloodbank.repository.UserProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Adds synthetic local demo rows and applies the requested empty-stock demo scenario once. */
@Component
@Profile("local")
public class LocalDemoDataInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(LocalDemoDataInitializer.class);
    private static final String DONOR_PASSWORD = "DemoDonor2026!";
    private static final String PATIENT_PASSWORD = "DemoPatient2026!";
    private static final Map<BloodGroup, Integer> INVENTORY = inventoryCounts();
    private static final List<DonorSeed> INITIAL_DONORS = List.of(
            new DonorSeed(BloodGroup.A_POSITIVE, "a-positive-1", "Demo Donor A Positive 1", "9990000001", DonorAvailability.AVAILABLE),
            new DonorSeed(BloodGroup.A_POSITIVE, "a-positive-2", "Demo Donor A Positive 2", "9990000002", DonorAvailability.AVAILABLE),
            new DonorSeed(BloodGroup.A_NEGATIVE, "a-negative-1", "Demo Donor A Negative 1", "9990000003", DonorAvailability.AVAILABLE),
            new DonorSeed(BloodGroup.B_POSITIVE, "b-positive-1", "Demo Donor B Positive 1", "9990000004", DonorAvailability.AVAILABLE),
            new DonorSeed(BloodGroup.B_NEGATIVE, "b-negative-1", "Demo Donor B Negative 1", "9990000005", DonorAvailability.UNAVAILABLE),
            new DonorSeed(BloodGroup.AB_POSITIVE, "ab-positive-1", "Demo Donor AB Positive 1", "9990000006", DonorAvailability.AVAILABLE),
            new DonorSeed(BloodGroup.AB_NEGATIVE, "ab-negative-1", "Demo Donor AB Negative 1", "9990000007", DonorAvailability.RECENTLY_DONATED),
            new DonorSeed(BloodGroup.O_POSITIVE, "o-positive-1", "Demo Donor O Positive 1", "9990000008", DonorAvailability.AVAILABLE),
            new DonorSeed(BloodGroup.O_POSITIVE, "o-positive-2", "Demo Donor O Positive 2", "9990000009", DonorAvailability.AVAILABLE),
            new DonorSeed(BloodGroup.O_NEGATIVE, "o-negative-1", "Demo Donor O Negative 1", "9990000010", DonorAvailability.AVAILABLE));
    private static final List<DonorSeed> DONORS = createDonorSeeds();
    private static final List<PatientSeed> PATIENTS = createPatientSeeds();

    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final DonorProfileRepository donorProfileRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final ComponentInventoryItemRepository componentInventoryRepository;
    private final DemoScenarioFlagRepository scenarioFlags;
    private final BloodRequestRepository bloodRequestRepository;
    private final PasswordEncoder passwordEncoder;

    public LocalDemoDataInitializer(AccountRepository accountRepository,
                                    UserProfileRepository userProfileRepository,
                                    DonorProfileRepository donorProfileRepository,
                                    InventoryItemRepository inventoryItemRepository,
                                    ComponentInventoryItemRepository componentInventoryRepository,
                                    DemoScenarioFlagRepository scenarioFlags,
                                    BloodRequestRepository bloodRequestRepository,
                                    PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.userProfileRepository = userProfileRepository;
        this.donorProfileRepository = donorProfileRepository;
        this.inventoryItemRepository = inventoryItemRepository;
        this.componentInventoryRepository = componentInventoryRepository;
        this.scenarioFlags = scenarioFlags;
        this.bloodRequestRepository = bloodRequestRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedInventory();
        seedDonors();
        seedPatientsAndRequests();
        applyEmptyStockDemoScenarioOnce();
        log.info("Local demo data is ready: sample donors, patients, and inventory are available.");
    }

    private void seedInventory() {
        INVENTORY.forEach((bloodGroup, units) -> inventoryItemRepository.findByBloodGroup(bloodGroup)
                .orElseGet(() -> inventoryItemRepository.save(new InventoryItem(bloodGroup, units))));
        for (BloodGroup group : BloodGroup.values()) {
            for (BloodComponent component : BloodComponent.values()) {
                if (component == BloodComponent.WHOLE_BLOOD) continue;
                int sampleUnits = 1 + (group.ordinal() + component.ordinal()) % 4;
                componentInventoryRepository.findByBloodGroupAndComponent(group, component)
                        .orElseGet(() -> componentInventoryRepository.save(
                                new ComponentInventoryItem(group, component, sampleUnits)));
            }
        }
    }

    private void seedDonors() {
        for (DonorSeed seed : DONORS) {
            String email = "demo.donor." + seed.slug() + "@example.com";
            if (accountRepository.existsByEmailIgnoreCase(email)) continue;

            Account account = accountRepository.save(new Account(
                    email, passwordEncoder.encode(DONOR_PASSWORD), AccountRole.USER));
            UserProfile profile = userProfileRepository.save(new UserProfile(
                    account, seed.name(), seed.phone(), UserType.DONOR));
            DonorProfile donor = new DonorProfile(profile, seed.bloodGroup());
            donor.setAvailability(seed.availability());
            donorProfileRepository.save(donor);
        }
    }

    private void applyEmptyStockDemoScenarioOnce() {
        String scenarioId = "empty-a-negative-b-negative-v1";
        if (scenarioFlags.existsById(scenarioId)) return;

        for (BloodGroup group : List.of(BloodGroup.A_NEGATIVE, BloodGroup.B_NEGATIVE)) {
            InventoryItem item = inventoryItemRepository.findByBloodGroup(group)
                    .orElseGet(() -> new InventoryItem(group, 0));
            item.setUnitsAvailable(0);
            inventoryItemRepository.save(item);
            for (BloodComponent component : BloodComponent.values()) {
                if (component == BloodComponent.WHOLE_BLOOD) continue;
                componentInventoryRepository.findByBloodGroupAndComponent(group, component).ifPresent(componentItem -> {
                    componentItem.setUnitsAvailable(0);
                    componentInventoryRepository.save(componentItem);
                });
            }
        }

        donorProfileRepository.findByBloodGroupOrderByCreatedAtAsc(BloodGroup.A_NEGATIVE).stream()
                .filter(donor -> donor.getUserProfile().getAccount().getEmail().startsWith("demo.donor."))
                .findFirst().ifPresent(donor -> {
                    donor.setAvailability(DonorAvailability.AVAILABLE);
                    donorProfileRepository.save(donor);
                });
        donorProfileRepository.findByBloodGroupOrderByCreatedAtAsc(BloodGroup.B_NEGATIVE).stream()
                .filter(donor -> donor.getUserProfile().getAccount().getEmail().startsWith("demo.donor."))
                .forEach(donor -> {
                    donor.setAvailability(DonorAvailability.UNAVAILABLE);
                    donorProfileRepository.save(donor);
                });

        scenarioFlags.save(new DemoScenarioFlag(scenarioId));
    }

    private void seedPatientsAndRequests() {
        int patientNumber = 0;
        for (PatientSeed seed : PATIENTS) {
            patientNumber++;
            UserProfile patient = findOrCreatePatient(seed.email(), seed.name(), seed.phone());
            if (!bloodRequestRepository.findByRequesterIdOrderByCreatedAtDesc(patient.getId()).isEmpty()) continue;

            BloodRequest request = new BloodRequest(patient, seed.bloodGroup(), 1 + patientNumber % 3,
                    "Demo Community Hospital " + (1 + patientNumber % 5),
                    (10 + patientNumber) + " Sample Road, Demo City");
            if (patientNumber == 2) request.setStatus(RequestStatus.UNDER_REVIEW);
            bloodRequestRepository.save(request);
        }
    }

    private UserProfile findOrCreatePatient(String email, String name, String phone) {
        Account account = accountRepository.findByEmailIgnoreCase(email).orElseGet(() ->
                accountRepository.save(new Account(email, passwordEncoder.encode(PATIENT_PASSWORD), AccountRole.USER)));
        return userProfileRepository.findByAccountId(account.getId()).orElseGet(() ->
                userProfileRepository.save(new UserProfile(account, name, phone, UserType.PATIENT)));
    }

    private static Map<BloodGroup, Integer> inventoryCounts() {
        Map<BloodGroup, Integer> values = new EnumMap<>(BloodGroup.class);
        values.put(BloodGroup.A_POSITIVE, 4);
        values.put(BloodGroup.A_NEGATIVE, 0);
        values.put(BloodGroup.B_POSITIVE, 3);
        values.put(BloodGroup.B_NEGATIVE, 0);
        values.put(BloodGroup.AB_POSITIVE, 2);
        values.put(BloodGroup.AB_NEGATIVE, 0);
        values.put(BloodGroup.O_POSITIVE, 6);
        values.put(BloodGroup.O_NEGATIVE, 1);
        return values;
    }

    private static List<DonorSeed> createDonorSeeds() {
        List<DonorSeed> seeds = new ArrayList<>(INITIAL_DONORS);
        BloodGroup[] groups = BloodGroup.values();
        DonorAvailability[] availability = DonorAvailability.values();
        for (int number = seeds.size() + 1; number <= 100; number++) {
            String suffix = String.format("%03d", number);
            seeds.add(new DonorSeed(groups[(number - 1) % groups.length], "sample-" + suffix,
                    "Demo Donor " + suffix, String.format("999%07d", number),
                    availability[(number - 1) % availability.length]));
        }
        return List.copyOf(seeds);
    }

    private static List<PatientSeed> createPatientSeeds() {
        List<PatientSeed> seeds = new ArrayList<>();
        seeds.add(new PatientSeed("demo.patient.one@example.com", "Demo Patient One", "9991000001", BloodGroup.B_NEGATIVE));
        seeds.add(new PatientSeed("demo.patient.two@example.com", "Demo Patient Two", "9991000002", BloodGroup.O_POSITIVE));
        BloodGroup[] groups = BloodGroup.values();
        for (int number = 3; number <= 30; number++) {
            String suffix = String.format("%02d", number);
            seeds.add(new PatientSeed("demo.patient." + suffix + "@example.com", "Demo Patient " + suffix,
                    String.format("9991%06d", number), groups[(number - 1) % groups.length]));
        }
        return List.copyOf(seeds);
    }

    private record DonorSeed(BloodGroup bloodGroup, String slug, String name, String phone,
                             DonorAvailability availability) { }
    private record PatientSeed(String email, String name, String phone, BloodGroup bloodGroup) { }
}
