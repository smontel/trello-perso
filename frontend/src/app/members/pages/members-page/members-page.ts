import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Component, computed, DestroyRef, effect, inject, input } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatListModule } from '@angular/material/list';
import { MatSelectModule } from '@angular/material/select';
import { Router, RouterLink } from '@angular/router';
import { Actions, ofType } from '@ngrx/effects';
import { Store } from '@ngrx/store';
import { take } from 'rxjs';

import { selectUser } from '../../../auth/auth.selectors';
import { ConfirmDialog, ConfirmDialogData } from '../../../shared/confirm-dialog/confirm-dialog';
import { WorkspaceActions } from '../../../workspaces/workspace.actions';
import { WorkspaceRole } from '../../../workspaces/workspace.models';
import { selectWorkspaceEntities } from '../../../workspaces/workspace.selectors';
import { MemberActions } from '../../member.actions';
import { Member } from '../../member.models';
import { selectAllMembers, selectMemberError, selectMemberStatus } from '../../member.selectors';

@Component({
  selector: 'app-members-page',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatListModule,
    MatIconModule
  ],
  templateUrl: './members-page.html',
  styleUrl: './members-page.scss'
})
export class MembersPage {
  private readonly fb = inject(FormBuilder);
  private readonly store = inject(Store);
  private readonly actions$ = inject(Actions);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly workspaceId = input.required<string>();

  protected readonly workspaceIdNum = computed(() => Number(this.workspaceId()));

  private readonly workspaceEntities = this.store.selectSignal(selectWorkspaceEntities);
  protected readonly workspace = computed(() => this.workspaceEntities()[this.workspaceIdNum()]);
  protected readonly canManage = computed(() => {
    const role = this.workspace()?.role;
    return role === 'OWNER' || role === 'ADMIN';
  });

  private readonly currentUser = this.store.selectSignal(selectUser);
  protected readonly currentUserId = computed(() => this.currentUser()?.id);

  protected readonly members = this.store.selectSignal(selectAllMembers);
  protected readonly status = this.store.selectSignal(selectMemberStatus);
  protected readonly error = this.store.selectSignal(selectMemberError);

  protected readonly assignableRoles: WorkspaceRole[] = ['ADMIN', 'MEMBER'];

  protected readonly form = this.fb.nonNullable.group({
    username: ['', [Validators.required]]
  });

  constructor() {
    this.store.dispatch(WorkspaceActions.loadWorkspaces());

    effect(() => {
      const workspaceId = this.workspaceIdNum();
      this.store.dispatch(MemberActions.clearMembers());
      this.store.dispatch(MemberActions.loadMembers({ workspaceId }));
    });

    this.destroyRef.onDestroy(() => {
      this.store.dispatch(MemberActions.clearMembers());
    });

    this.actions$.pipe(ofType(MemberActions.addMemberSuccess), takeUntilDestroyed()).subscribe(() => {
      this.form.reset({ username: '' });
    });
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.store.dispatch(MemberActions.addMember({ workspaceId: this.workspaceIdNum(), request: this.form.getRawValue() }));
  }

  protected canChangeRole(member: Member): boolean {
    return this.canManage() && member.role !== 'OWNER';
  }

  protected canRemove(member: Member): boolean {
    if (member.role === 'OWNER') {
      return false;
    }
    return member.userId === this.currentUserId() || this.canManage();
  }

  protected onRoleChange(member: Member, role: WorkspaceRole): void {
    if (role === member.role) {
      return;
    }
    this.store.dispatch(
      MemberActions.updateMemberRole({ workspaceId: this.workspaceIdNum(), membershipId: member.membershipId, request: { role } })
    );
  }

  protected removeMember(member: Member): void {
    const isSelf = member.userId === this.currentUserId();
    this.dialog
      .open<ConfirmDialog, ConfirmDialogData, boolean>(ConfirmDialog, {
        data: {
          title: 'Retirer le membre',
          message: `Retirer ${member.firstName} ${member.lastName} (${member.username}) de ce workspace ?`
        }
      })
      .afterClosed()
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        this.store.dispatch(MemberActions.removeMember({ workspaceId: this.workspaceIdNum(), membershipId: member.membershipId }));
        if (isSelf) {
          this.actions$.pipe(ofType(MemberActions.removeMemberSuccess), take(1)).subscribe(() => {
            void this.router.navigateByUrl('/workspaces');
          });
        }
      });
  }
}
