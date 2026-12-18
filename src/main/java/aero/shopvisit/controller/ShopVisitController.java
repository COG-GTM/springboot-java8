package aero.shopvisit.controller;

import aero.shopvisit.model.ShopVisit;
import aero.shopvisit.service.ShopVisitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ShopVisitController {

    @Autowired
    private ShopVisitService shopVisitService;

    @RequestMapping("/shop-visits")
    public List<ShopVisit> getAllShopVisits() {
        return shopVisitService.getAllShopVisits();
    }

    @RequestMapping("/shop-visits/{id}")
    public ShopVisit getShopVisit(@PathVariable String id) {
        return shopVisitService.getShopVisit(id);
    }

    @RequestMapping(method = RequestMethod.POST, value = "/shop-visits")
    public void addShopVisit(@RequestBody ShopVisit shopVisit) {
        shopVisitService.addShopVisit(shopVisit);
    }

    @RequestMapping(method = RequestMethod.PUT, value = "/shop-visits/{id}")
    public void updateShopVisit(@PathVariable String id, @RequestBody ShopVisit shopVisit) {
        shopVisitService.updateShopVisit(id, shopVisit);
    }

    @RequestMapping(method = RequestMethod.DELETE, value = "/shop-visits/{id}")
    public void deleteShopVisit(@PathVariable String id) {
        shopVisitService.deleteShopVisit(id);
    }

    @RequestMapping("/shop-visits/quote-above/{usd}")
    public List<ShopVisit> quotesAbove(@PathVariable Long usd) {
        return shopVisitService.quotesAbove(usd);
    }

    @RequestMapping("/shop-visits/ranked")
    public List<ShopVisit> rankByQuoteValue() {
        return shopVisitService.rankByQuoteValue();
    }
}
