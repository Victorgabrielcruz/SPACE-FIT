package com.spacefit.storefrontcontent.infrastructure.transaction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Documenta os cenários automatizados de {@code SpringAfterCommitExecutorTest}. */
class SpringAfterCommitExecutorTest {
	/** Verifica o comportamento descrito pelo cenário {@code clearTransactionState}. */
	@AfterEach
	void clearTransactionState() {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
		TransactionSynchronizationManager.setActualTransactionActive(false);
	}

	/** Verifica o comportamento descrito pelo cenário {@code runsOnlyAfterCommitAndNotAfterRollback}. */
	@Test
	void runsOnlyAfterCommitAndNotAfterRollback() {
		Runnable committed = mock(Runnable.class);
		TransactionSynchronizationManager.setActualTransactionActive(true);
		TransactionSynchronizationManager.initSynchronization();
		new SpringAfterCommitExecutor().execute(committed);
		verify(committed, never()).run();
		TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
		verify(committed).run();

		TransactionSynchronizationManager.clearSynchronization();
		TransactionSynchronizationManager.initSynchronization();
		Runnable rolledBack = mock(Runnable.class);
		new SpringAfterCommitExecutor().execute(rolledBack);
		TransactionSynchronizationManager.getSynchronizations().forEach(sync ->
				sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
		verify(rolledBack, never()).run();
	}
}
