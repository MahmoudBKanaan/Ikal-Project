export class RefreshQueue {
  private pending: Promise<boolean> | null = null;

  run(refresh: () => Promise<boolean>): Promise<boolean> {
    this.pending ??= refresh().finally(() => {
      this.pending = null;
    });
    return this.pending;
  }
}
