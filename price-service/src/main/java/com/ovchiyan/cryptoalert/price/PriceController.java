package com.ovchiyan.cryptoalert.price;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/prices")
public class PriceController {

    private final PriceService priceService;

    public PriceController(PriceService priceService) {
        this.priceService = priceService;
    }

    @GetMapping("/latest")
    public List<PriceResponse> latest() {
        return priceService.latestPrices();
    }

    @GetMapping("/{symbol}/history")
    public List<PriceResponse> history(@PathVariable String symbol,
                                       @RequestParam(defaultValue = "60") int minutes) {
        return priceService.history(symbol, minutes);
    }
}
