package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.agent.tool.Tool;
import my.edu.taylors.ap.data.DataAccessException;
import my.edu.taylors.ap.scenario.common.RuleViolationException;

public class MyOrderTools {

    static final String QUILLMARK = "generated";

    private MyOrderService orderService;

    public MyOrderTools(MyOrderService orderService) {
        this.orderService = orderService;
    }

    @Tool("Check an order and calculate its quotation.")
    public String quoteOrder(String items, boolean dineIn)
            throws RuleViolationException, DataAccessException {

        return orderService.quoteOrder(items, dineIn);
    }
}
