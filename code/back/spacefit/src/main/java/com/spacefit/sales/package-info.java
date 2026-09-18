/** Counter sales use the public Catalog and Payment boundaries in one local transaction. */
@org.springframework.modulith.ApplicationModule(
        displayName = "Sales",
        allowedDependencies = {"catalog", "payment"})
package com.spacefit.sales;
