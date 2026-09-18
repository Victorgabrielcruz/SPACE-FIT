package com.spacefit.payment.application.port;

import com.spacefit.payment.application.PaymentAdminFilter;
import com.spacefit.payment.application.PaymentAdminPage;

public interface PaymentAdminReadRepository {
	PaymentAdminPage search(PaymentAdminFilter filter, int page, int size);
}
