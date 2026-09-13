package com.spacefit.storefrontcontent.application.port;

/** Define o contrato de aplicação {@code AfterCommitExecutor}. */
public interface AfterCommitExecutor {

	/** Executa ou agenda a ação somente depois da confirmação da transação atual. */
	void execute(Runnable action);
}
