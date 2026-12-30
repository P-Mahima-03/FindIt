package com.findit.config;

import com.findit.model.*;
import com.findit.repo.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seed(
            UserRepository users,
            ItemRepository items,
            ClaimRepository claims,
            ItemCategoryRepository categories,
            NotificationRepository notifications,
            ActivityLogRepository logs,
            PasswordEncoder encoder,
            @Value("${findit.demo.seed:true}") boolean demoSeed
    ) {
        return args -> {
            // Seed default categories (idempotent)
            seedCategories(categories);
            if (!demoSeed) return;

            // Seed all 4 role demo accounts (idempotent)
            User admin = ensureUser(users, encoder,
                    "Admin Officer", "admin@findit.app", "Admin@123",
                    "+1 555-0100", "Campus Security", Role.ADMIN);

            User moderator = ensureUser(users, encoder,
                    "Jordan Vance", "moderator@findit.app", "Mod@123",
                    "+1 555-0115", "Trust & Moderation", Role.MODERATOR);

            User staff = ensureUser(users, encoder,
                    "Priya Nair", "staff@findit.app", "Staff@123",
                    "+1 555-0125", "Student Union Helpdesk", Role.STAFF);

            User student = ensureUser(users, encoder,
                    "Demo Student", "student@example.com", "Student@123",
                    "+1 555-0142", "Computer Science", Role.STUDENT);

            User desk = ensureUser(users, encoder,
                    "Campus Desk", "desk@example.com", "Campus@123",
                    "+1 555-0199", "Student Union Desk", Role.STUDENT);

            User maya = ensureUser(users, encoder,
                    "Maya Lin", "maya@findit.app", "Maya@123",
                    "+1 555-0177", "Design Studies", Role.STUDENT);

            // Attach reporter entity to any legacy items from earlier schema
            List<Item> unlinked = items.findByReporterIsNull();
            for (Item item : unlinked) {
                if ("student@example.com".equalsIgnoreCase(item.getReporterEmail())) {
                    item.setReporter(student);
                } else if ("desk@example.com".equalsIgnoreCase(item.getReporterEmail())) {
                    item.setReporter(desk);
                } else {
                    item.setReporter(student);
                }
                items.save(item);
            }

            if (items.count() == 0) {
                LocalDate today = LocalDate.now();

                Item i1 = saveItem(items, student, "Blue hydroflask bottle",
                        "Matte blue 32oz stainless-steel bottle with a small mountain sticker near the bottom.",
                        ItemType.LOST, "Accessories", "Central Library, 2nd Floor", today.minusDays(1), ItemStatus.OPEN, false, null);

                Item i2 = saveItem(items, student, "Black wireless earbuds",
                        "Black wireless earbuds in a matte charging case found near the cafeteria exit. Describe serial or stickers to claim.",
                        ItemType.FOUND, "Electronics", "College Cafeteria", today, ItemStatus.OPEN, false, null);

                Item i3 = saveItem(items, maya, "Silver MacBook charger",
                        "Apple 67W USB-C power adapter with braided cable left beside a corner power outlet.",
                        ItemType.FOUND, "Electronics", "Design Studio B", today.minusDays(2), ItemStatus.CLAIM_PENDING, false, null);
                i3.setStaffVerified(true);
                i3.setVerifiedBy(staff);
                i3.setVerifiedAt(LocalDateTime.now().minusDays(1));
                i3.setAssignedStaff(staff);
                i3.setStaffNotes("Power adapter tested and logged at helpdesk shelf B2.");
                items.save(i3);

                Item i4 = saveItem(items, student, "Brown leather wallet",
                        "Slim bi-fold leather wallet containing a student transit card and gym pass.",
                        ItemType.LOST, "Bags & Wallets", "North Bus Stop", today.minusDays(3), ItemStatus.OPEN, false, null);

                Item i5 = saveItem(items, desk, "Keychain with brass key",
                        "Three silver keys on a braided green lanyard with a small brass tag.",
                        ItemType.FOUND, "Keys", "Science Block Lobby", today.minusDays(4), ItemStatus.HANDED_OVER, false, null);
                i5.setStaffVerified(true);
                i5.setVerifiedBy(staff);
                i5.setVerifiedAt(LocalDateTime.now().minusDays(3));
                i5.setHandoverToName(maya.getFullName());
                i5.setHandoverToEmail(maya.getEmail());
                i5.setHandoverStudentId("STU-2026-0419");
                i5.setHandoverBy(staff);
                i5.setHandoverAt(LocalDateTime.now().minusDays(2));
                i5.setHandoverNote("Verified student ID and matching brass tag engraving.");
                items.save(i5);

                Item i6 = saveItem(items, maya, "Canvas tote bag",
                        "Cream canvas tote bag containing two sketchbooks and a pencil pouch.",
                        ItemType.LOST, "Bags & Wallets", "Main Auditorium", today.minusDays(2), ItemStatus.OPEN, false, null);

                Item i7 = saveItem(items, desk, "Calculus textbook (9th ed)",
                        "Hardcover calculus textbook with light pencil notes in chapter 4.",
                        ItemType.FOUND, "Books & Stationery", "Engineering Hall 204", today.minusDays(5), ItemStatus.VERIFIED, false, null);
                i7.setStaffVerified(true);
                i7.setVerifiedBy(staff);
                i7.setVerifiedAt(LocalDateTime.now().minusDays(4));
                i7.setAssignedStaff(staff);
                i7.setStaffNotes("Kept in Helpdesk Book Cabinet #1.");
                items.save(i7);

                Item i8 = saveItem(items, student, "Olive windbreaker jacket",
                        "Size M olive green lightweight jacket left on a bench after evening practice.",
                        ItemType.LOST, "Clothing", "Sports Complex", today.minusDays(6), ItemStatus.OPEN, false, null);

                Item i9 = saveItem(items, maya, "Student ID Card - R. Patel",
                        "University ID card found on the walkway near the east courtyard.",
                        ItemType.FOUND, "Documents", "East Courtyard", today.minusDays(1), ItemStatus.OPEN, false, null);

                Item i10 = saveItem(items, desk, "Graphing calculator TI-84",
                        "Black TI-84 Plus CE calculator left in exam room 112.",
                        ItemType.FOUND, "Electronics", "Exam Hall 112", today.minusDays(3), ItemStatus.OPEN, true,
                        "Duplicate listing suspected — please verify serial number.");
                i10.setFlaggedBy(maya);
                i10.setFlaggedAt(LocalDateTime.now().minusHours(8));
                i10.setModerationStatus(ModerationStatus.FLAGGED);
                items.save(i10);

                // Duplicate candidate for moderator duplicate-detection demo
                Item i11 = saveItem(items, student, "Graphing calculator TI-84 Plus",
                        "Found a black TI-84 calculator near exam room 112 desk row 3.",
                        ItemType.FOUND, "Electronics", "Exam Hall 112", today.minusDays(2), ItemStatus.OPEN, false, null);

                Claim pendingClaim = new Claim();
                pendingClaim.setItem(i3);
                pendingClaim.setClaimant(student);
                pendingClaim.setClaimantName(student.getFullName());
                pendingClaim.setClaimantEmail(student.getEmail());
                pendingClaim.setProof("It has a tiny teal cable tie near the USB-C end and faint initials 'DS' scratched under the plug.");
                pendingClaim.setStatus(ClaimStatus.PENDING);
                pendingClaim.setCreatedAt(LocalDateTime.now().minusHours(5));
                claims.save(pendingClaim);

                Claim disputedClaim = new Claim();
                disputedClaim.setItem(i3);
                disputedClaim.setClaimant(desk);
                disputedClaim.setClaimantName(desk.getFullName());
                disputedClaim.setClaimantEmail(desk.getEmail());
                disputedClaim.setProof("Looks identical to the 67W charger missing from the union desk drawer.");
                disputedClaim.setStatus(ClaimStatus.DISPUTED);
                disputedClaim.setDisputed(true);
                disputedClaim.setDisputeReason("Two students claimed the same MacBook charger; needs moderator review.");
                disputedClaim.setDisputedAt(LocalDateTime.now().minusHours(3));
                disputedClaim.setCreatedAt(LocalDateTime.now().minusHours(4));
                claims.save(disputedClaim);

                Claim handedOverClaim = new Claim();
                handedOverClaim.setItem(i5);
                handedOverClaim.setClaimant(maya);
                handedOverClaim.setClaimantName(maya.getFullName());
                handedOverClaim.setClaimantEmail(maya.getEmail());
                handedOverClaim.setProof("The brass tag is engraved with 'ML-04' and the green lanyard has a knotted end.");
                handedOverClaim.setStatus(ClaimStatus.HANDED_OVER);
                handedOverClaim.setReviewNote("Verified engraving matches in person.");
                handedOverClaim.setReviewedBy(staff);
                handedOverClaim.setReviewedAt(LocalDateTime.now().minusDays(2));
                handedOverClaim.setHandoverVerified(true);
                handedOverClaim.setHandoverStudentId("STU-2026-0419");
                handedOverClaim.setHandoverBy(staff);
                handedOverClaim.setHandoverAt(LocalDateTime.now().minusDays(2));
                handedOverClaim.setHandoverNote("ID checked and signed out.");
                handedOverClaim.setCreatedAt(LocalDateTime.now().minusDays(3));
                claims.save(handedOverClaim);

                if (logs.count() == 0) {
                    seedLog(logs, student, "ITEM_CREATED", "ITEM", i1.getId(), "Demo Student posted a LOST report: " + i1.getTitle(), 22);
                    seedLog(logs, staff, "ITEM_VERIFIED", "ITEM", i3.getId(), "Priya Nair verified item \"" + i3.getTitle() + "\" at helpdesk.", 18);
                    seedLog(logs, student, "CLAIM_SUBMITTED", "CLAIM", pendingClaim.getId(), "Demo Student submitted a claim for \"" + i3.getTitle() + "\".", 5);
                    seedLog(logs, desk, "CLAIM_DISPUTED", "CLAIM", disputedClaim.getId(), "Disputed claim escalated on \"" + i3.getTitle() + "\" for moderator review.", 3);
                    seedLog(logs, staff, "CLAIM_HANDED_OVER", "CLAIM", handedOverClaim.getId(), "Priya Nair verified ID STU-2026-0419 and handed over \"" + i5.getTitle() + "\" to Maya Lin.", 48);
                    seedLog(logs, maya, "ITEM_FLAGGED", "ITEM", i10.getId(), "Maya Lin flagged \"" + i10.getTitle() + "\" for review.", 8);
                    seedLog(logs, moderator, "SYSTEM_READY", "SYSTEM", null, "Moderation queue active and monitoring duplicates.", 24);
                    seedLog(logs, admin, "SYSTEM_READY", "SYSTEM", null, "FindIt 4-role platform initialized with RBAC enabled.", 72);
                }

                if (notifications.count() == 0) {
                    seedNotif(notifications, student, "Welcome to FindIt",
                            "Report lost/found items and track ownership claims directly from your dashboard.", "INFO");
                    seedNotif(notifications, staff, "New Found Item Needs Verification",
                            "\"Black wireless earbuds\" at College Cafeteria is awaiting helpdesk verification.", "INFO");
                    seedNotif(notifications, moderator, "Moderation Queue Alert",
                            "1 flagged item, 1 disputed claim, and 1 potential duplicate pair require attention.", "MODERATION");
                    seedNotif(notifications, admin, "Platform Ready",
                            "All four role dashboards (Student, Staff, Moderator, Admin) are active.", "SYSTEM");
                }
            }
        };
    }

    private void seedCategories(ItemCategoryRepository repo) {
        List<String[]> defaults = List.of(
                new String[]{"Electronics", "Phones, laptops, chargers, earbuds, and calculators"},
                new String[]{"Accessories", "Bottles, watches, glasses, umbrellas, and jewelry"},
                new String[]{"Documents", "ID cards, notebooks, certificates, and passes"},
                new String[]{"Keys", "Room keys, vehicle keys, and lanyards"},
                new String[]{"Bags & Wallets", "Backpacks, tote bags, wallets, and pouches"},
                new String[]{"Clothing", "Jackets, hoodies, scarves, and sportswear"},
                new String[]{"Books & Stationery", "Textbooks, lab manuals, and pencil cases"},
                new String[]{"Other", "Items that do not fit into other categories"}
        );
        for (String[] def : defaults) {
            if (!repo.existsByNameIgnoreCase(def[0])) {
                ItemCategory c = new ItemCategory();
                c.setName(def[0]);
                c.setDescription(def[1]);
                c.setActive(true);
                repo.save(c);
            }
        }
    }

    private User ensureUser(
            UserRepository repo,
            PasswordEncoder encoder,
            String fullName,
            String email,
            String rawPassword,
            String phone,
            String dept,
            Role role
    ) {
        return repo.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setFullName(fullName);
            u.setEmail(email);
            u.setPasswordHash(encoder.encode(rawPassword));
            u.setPhone(phone);
            u.setDepartment(dept);
            u.setRole(role);
            u.setEnabled(true);
            return repo.save(u);
        });
    }

    private Item saveItem(
            ItemRepository repo,
            User reporter,
            String title,
            String desc,
            ItemType type,
            String category,
            String location,
            LocalDate date,
            ItemStatus status,
            boolean flagged,
            String flagReason
    ) {
        Item item = new Item();
        item.setTitle(title);
        item.setDescription(desc);
        item.setType(type);
        item.setCategory(category);
        item.setLocation(location);
        item.setEventDate(date);
        item.setReporter(reporter);
        item.setReporterName(reporter.getFullName());
        item.setReporterEmail(reporter.getEmail());
        item.setStatus(status);
        item.setFlagged(flagged);
        item.setFlagReason(flagReason);
        item.setModerationStatus(flagged ? ModerationStatus.FLAGGED : ModerationStatus.NONE);
        item.setCreatedAt(date.atTime(10, 30));
        item.setUpdatedAt(date.atTime(10, 30));
        return repo.save(item);
    }

    private void seedLog(
            ActivityLogRepository logs,
            User actor,
            String action,
            String entityType,
            Long entityId,
            String details,
            int hoursAgo
    ) {
        ActivityLog log = new ActivityLog();
        log.setActorEmail(actor.getEmail());
        log.setActorName(actor.getFullName());
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        log.setCreatedAt(LocalDateTime.now().minusHours(hoursAgo));
        logs.save(log);
    }

    private void seedNotif(NotificationRepository repo, User user, String title, String message, String type) {
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.now().minusMinutes(30));
        repo.save(n);
    }
}
