package com.spacefit.storefrontcontent.infrastructure.transaction;

import com.spacefit.storefrontcontent.application.port.AfterCommitExecutor;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public final class SpringAfterCommitExecutor implements AfterCommitExecutor {

	@Override
	public void execute(Runnable action) {
		if (TransactionSynchronizationManager.isActualTransactionActive()
				&& TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override public void afterCommit() { action.run(); }
			});
			return;
		}
		action.run();
	}
}
