package my.edu.taylors.ap.scenario;

import my.edu.taylors.ap.config.GroupSeeder;
import my.edu.taylors.ap.scenario.common.RuleViolationException;
import my.edu.taylors.ap.scenario.mine.MyMenuCatalog;
import my.edu.taylors.ap.scenario.mine.MyOrderService;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class MyOrderServiceTest {

    static final String QUILLMARK = "generated";

    static final ZoneId KL =
            ZoneId.of("Asia/Kuala_Lumpur");

    static final Path MENU_FILE = Path.of(
            "scenarios",
            "s1-kopitiam",
            "data",
            "menu.json"
    );

    // Creates the service using a fixed date and time
    MyOrderService serviceAt(String time) {

        Clock clock = Clock.fixed(
                LocalDateTime.parse(time)
                        .atZone(KL)
                        .toInstant(),
                KL
        );

        MyMenuCatalog catalog =
                new MyMenuCatalog(MENU_FILE);

        return new MyOrderService(
                catalog,
                GroupSeeder.profileFor(1),
                clock
        );
    }

    // K2: Reject more than 5 Teh Tarik before 9 AM
    @Test
    void testRushHourRejectsSixTehTarik() {

        MyOrderService service =
                serviceAt("2026-11-23T08:59");

        assertThrows(
                RuleViolationException.class,
                () -> service.quoteOrder("D01x6", false)
        );
    }

    // K2: Allow exactly 5 Teh Tarik
    @Test
    void testRushHourAllowsFiveTehTarik() throws Exception {

        MyOrderService service =
                serviceAt("2026-11-23T08:59");

        String result =
                service.quoteOrder("D01x5", false);

        assertTrue(result.contains("Teh Tarik"));
    }

    // K2: No rush-hour limit at 9 AM
    @Test
    void testNoRushHourAtNine() throws Exception {

        MyOrderService service =
                serviceAt("2026-11-23T09:00");

        String result =
                service.quoteOrder("D01x6", false);

        assertTrue(result.contains("Teh Tarik"));
    }

    // K2: No rush-hour limit on Saturday
    @Test
    void testNoRushHourOnSaturday() throws Exception {

        MyOrderService service =
                serviceAt("2026-11-28T08:00");

        String result =
                service.quoteOrder("D01x6", false);

        assertTrue(result.contains("Teh Tarik"));
    }

    // K2: Duplicate order lines must be combined
    @Test
    void testDuplicateTehTarikLines() {

        MyOrderService service =
                serviceAt("2026-11-23T08:00");

        assertThrows(
                RuleViolationException.class,
                () -> service.quoteOrder("D01x3,D01x3", false)
        );
    }

    // K1: Free Kaya Toast at 3 PM
    @Test
    void testAfternoonTreatAtThree() throws Exception {

        MyOrderService service =
                serviceAt("2026-11-23T15:00");

        String result =
                service.quoteOrder("F06x2,F01x1", false);

        assertTrue(result.contains("K01) = FREE"));
    }

    // K1: Free Kaya Toast at 5:59 PM
    @Test
    void testAfternoonTreatAtFiveFiftyNine() throws Exception {

        MyOrderService service =
                serviceAt("2026-11-23T17:59");

        String result =
                service.quoteOrder("F06x2,F01x1", false);

        assertTrue(result.contains("K01) = FREE"));
    }

    // K1: No free toast at 6 PM
    @Test
    void testNoAfternoonTreatAtSix() throws Exception {

        MyOrderService service =
                serviceAt("2026-11-23T18:00");

        String result =
                service.quoteOrder("F06x2,F01x1", false);

        assertFalse(result.contains("K01) = FREE"));
    }

    // K1: No free toast below RM26.90
    @Test
    void testNoAfternoonTreatBelowThreshold() throws Exception {

        MyOrderService service =
                serviceAt("2026-11-23T15:00");

        String result =
                service.quoteOrder("F06x2,D02x2", false);

        assertFalse(result.contains("K01) = FREE"));
    }
}
