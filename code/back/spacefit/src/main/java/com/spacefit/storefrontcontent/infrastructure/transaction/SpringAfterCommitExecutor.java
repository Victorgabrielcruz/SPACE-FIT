package com.spacefit.storefrontcontent.infrastructure.transaction;

import com.spacefit.storefrontcontent.application.port.AfterCommitExecutor;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Executa efeitos colaterais apenas depois da confirmação da transação Spring. */
public final class SpringAfterCommitExecutor implements AfterCommitExecutor {

	/** {@inheritDoc} */
	@Override
	public void execute(Runnable action) {
		if (TransactionSynchronizationManager.isActualTransactionActive()
				&& TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				/** {@inheritDoc} */
				@Override public void afterCommit() { action.run(); }
			});
			return;
		}
		action.run();
	}
}
