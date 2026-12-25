package com.axonivy.utils.dmn.rule.engine.demo;

import org.apache.commons.lang3.StringUtils;

import com.axonivy.utils.dmn.rule.engine.demo.InvoicePricingDialog.InvoicePricingDialogData;

import ch.ivyteam.ivy.environment.Ivy;

public final class InvoicePricingPage {

  private InvoicePricingPage() {}

  public static void priced(InvoicePricingDialogData data) {
    var decided = StringUtils.isBlank(data.getErrorCode());
    data.setPreviousTotal(decided ? data.getLastTotal() : null);
    if (decided) {
      data.setLastTotal(data.getInvoice().getTotal());
    }
    data.setTable(table(decided ? data.getInvoice() : null));
  }

  private static RuleTable table(Invoice decided) {
    try {
      var table = DiscountTable.read();
      if (decided != null) {
        DiscountTable.markMatching(table, decided);
      }
      return table;
    } catch (RuntimeException ex) {
      Ivy.log().warn("The table " + DiscountTable.DECISION + " cannot be shown: " + ex.getMessage(), ex);
      return null;
    }
  }
}
