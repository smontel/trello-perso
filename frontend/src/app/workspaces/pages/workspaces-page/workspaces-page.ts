import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { Store } from '@ngrx/store';

import { AuthActions } from '../../../auth/auth.actions';
import { selectUser } from '../../../auth/auth.selectors';

@Component({
  selector: 'app-workspaces-page',
  imports: [MatCardModule, MatButtonModule],
  templateUrl: './workspaces-page.html'
})
export class WorkspacesPage {
  private readonly store = inject(Store);

  protected readonly user = this.store.selectSignal(selectUser);

  protected logout(): void {
    this.store.dispatch(AuthActions.logout());
  }
}
