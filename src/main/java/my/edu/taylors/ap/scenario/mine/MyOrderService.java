package my.edu.taylors.ap.scenario.mine;

import my.edu.taylors.ap.config.GroupProfile;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.common.Money;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MyOrderService {

    static final String QUILLMARK = "generated";

    private final MyMenuCatalog menuCatalog;
    private final int freeToastThresholdSen;
    private final int rushHourTehTarikCap;
    private final int rushHourEndMinute;
    private final Clock clock;

    public MyOrderService(MyMenuCatalog menuCatalog,
                          GroupProfile profile,
                          Clock clock) {

        this.menuCatalog = menuCatalog;
        this.freeToastThresholdSen = profile.param("T");
        this.rushHourTehTarikCap = profile.param("N");
        this.rushHourEndMinute = profile.param("H");
        this.clock = clock;
    }

    // Checks K2 - Rush-hour Teh Tarik limit
    public void checkRushHourLimit(int tehTarikQuantity)
            throws RuleViolationException {

        LocalDateTime now = LocalDateTime.now(clock);

        int currentMinute = now.getHour() * 60 + now.getMinute();

        boolean weekday = now.getDayOfWeek().getValue() <= 5;

        if (weekday
                && currentMinute < rushHourEndMinute
                && tehTarikQuantity > rushHourTehTarikCap) {

            throw new RuleViolationException(
                    "K2",
                    "Maximum " + rushHourTehTarikCap
                            + " Teh Tarik allowed before 09:00 on weekdays."
            );
        }
    }

    // Creates an order quotation and applies K1 and K2
    public String quoteOrder(String items, boolean dineIn)
            throws RuleViolationException, DataAccessException {

        if (items == null || items.isBlank()) {
            throw new RuleViolationException(
                    "FORMAT", "Please provide your order items."
            );
        }

        Map<String, Integer> quantities = new LinkedHashMap<>();
        Map<String, MyMenuItem> selectedItems = new LinkedHashMap<>();

        // Read the customer's order
        String[] orderLines = items.split(",");

        for (String line : orderLines) {

            String[] parts = line.trim().split("(?i)\\s*x\\s*");

            if (parts.length != 2 || parts[0].isBlank()) {
                throw new RuleViolationException(
                        "FORMAT", "Use item format such as D01x2,F03x1."
                );
            }

            String code = parts[0].trim().toUpperCase();

            int quantity;

            try {
                quantity = Integer.parseInt(parts[1].trim());
            } catch (NumberFormatException e) {
                throw new RuleViolationException(
                        "QTY", "Please enter a valid item quantity."
                );
            }

            if (quantity < 1 || quantity > 20) {
                throw new RuleViolationException(
                        "QTY", "Quantity must be between 1 and 20."
                );
            }

            Optional<MyMenuItem> result = menuCatalog.findByCode(code);

            if (!result.isPresent()) {
                throw new RuleViolationException(
                        "MENU", "Unknown menu item: " + code
                );
            }

            MyMenuItem item = result.get();

            if (!item.available()) {
                throw new RuleViolationException(
                        "MENU", item.name() + " is currently unavailable."
                );
            }

            int oldQuantity = quantities.getOrDefault(code, 0);

            quantities.put(code, oldQuantity + quantity);
            selectedItems.put(code, item);
        }

        // Check K2 before calculating the order
        int tehTarikQuantity =
                quantities.getOrDefault("D01", 0);

        checkRushHourLimit(tehTarikQuantity);

        // Calculate the order subtotal
        long subtotalSen = 0;

        StringBuilder result = new StringBuilder();

        result.append("Order type: ");
        result.append(dineIn ? "Dine-in\n" : "Takeaway\n");
        result.append("\nOrder details:\n");

        for (Map.Entry<String, Integer> entry : quantities.entrySet()) {

            MyMenuItem item = selectedItems.get(entry.getKey());

            int quantity = entry.getValue();

            long lineTotal =
                    (long) item.priceSen() * quantity;

            subtotalSen += lineTotal;

            result.append(quantity)
                    .append(" x ")
                    .append(item.name())
                    .append(" (")
                    .append(item.code())
                    .append(") = ")
                    .append(Money.rm(lineTotal))
                    .append("\n");
        }

        // Check K1 - Afternoon Treat
        LocalDateTime now = LocalDateTime.now(clock);

        int currentMinute =
                now.getHour() * 60 + now.getMinute();

        boolean afternoonTime =
                currentMinute >= 15 * 60
                        && currentMinute < 18 * 60;

        boolean freeToast =
                afternoonTime
                        && subtotalSen >= freeToastThresholdSen;

        if (freeToast) {

            Optional<MyMenuItem> toastResult =
                    menuCatalog.findByCode("K01");

            if (!toastResult.isPresent()
                    || !toastResult.get().available()) {

                throw new RuleViolationException(
                        "K1", "Kaya Toast is currently unavailable."
                );
            }

            MyMenuItem toast = toastResult.get();

            result.append("\n1 x ")
                    .append(toast.name())
                    .append(" (K01) = FREE\n");
        }

        result.append("\nSubtotal: ")
                .append(Money.rm(subtotalSen));

        if (freeToast) {
            result.append("\nK1: One free Kaya Toast awarded!");
        }

        result.append("\nK2: Rush-hour limit checked.");

        return result.toString();
    }
}
