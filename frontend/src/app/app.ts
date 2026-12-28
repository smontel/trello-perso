import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterOutlet } from '@angular/router';
import { Store } from '@ngrx/store';

import { AuthActions } from './auth/auth.actions';
import { selectIsAuthenticated, selectUser } from './auth/auth.selectors';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, MatToolbarModule, MatButtonModule],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App {
  private readonly store = inject(Store);

  protected readonly isAuthenticated = this.store.selectSignal(selectIsAuthenticated);
  protected readonly user = this.store.selectSignal(selectUser);

  protected logout(): void {
    this.store.dispatch(AuthActions.logout());
  }
}
