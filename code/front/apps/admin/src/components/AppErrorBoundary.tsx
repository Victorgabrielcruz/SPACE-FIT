import { Component, type ReactNode } from 'react';
import { DataState } from '@space-fit/ui';

type Props = { children: ReactNode; resetKey: string };
type State = { error: Error | null; resetKey: string };

export class AppErrorBoundary extends Component<Props, State> {
  override state: State = { error: null, resetKey: this.props.resetKey };

  static getDerivedStateFromError(error: Error): Partial<State> {
    return { error };
  }

  static getDerivedStateFromProps(props: Props, state: State): Partial<State> | null {
    return props.resetKey === state.resetKey ? null : { error: null, resetKey: props.resetKey };
  }

  override render() {
    if (this.state.error) {
      return (
        <DataState
          kind="error"
          title="Não foi possível exibir esta tela"
          description="Navegue para outra área e tente novamente. Nenhum dado sensível foi registrado."
        />
      );
    }
    return this.props.children;
  }
}
