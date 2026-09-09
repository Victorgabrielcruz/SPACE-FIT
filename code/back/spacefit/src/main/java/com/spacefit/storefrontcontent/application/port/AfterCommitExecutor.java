package com.spacefit.storefrontcontent.application.port;

public interface AfterCommitExecutor {

	void execute(Runnable action);
}
