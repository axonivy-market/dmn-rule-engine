package com.axonivy.utils.dmn.rule.engine.demo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public final class InvoiceTotals {

  private static final int CENTS = 2;

  private InvoiceTotals() {}

  public static void sumLines(Invoice invoice) {
    var lines = invoice.getLines();
    lines.forEach(line -> line.setAmount(line.getUnitPrice().multiply(new BigDecimal(line.getQuantity()))));
    invoice.setOrderAmount(lines.stream().map(InvoiceLine::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
  }

  public static void apply(Invoice invoice) {
    var amount = invoice.getOrderAmount();
    invoice.setDiscountAmount(percentOf(amount, invoice.getDiscountPercent()));
    invoice.setSpecialDiscountAmount(percentOf(amount, invoice.getSpecialDiscountPercent()));
    invoice.setTotal(amount.subtract(invoice.getDiscountAmount()).subtract(invoice.getSpecialDiscountAmount()));
  }

  private static BigDecimal percentOf(BigDecimal amount, BigDecimal percent) {
    return amount.multiply(Objects.requireNonNullElse(percent, BigDecimal.ZERO))
        .movePointLeft(2)
        .setScale(CENTS, RoundingMode.HALF_UP);
  }
}
