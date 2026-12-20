
import { Routes } from '@angular/router';

import { Accounts } from './accounts/accounts';
import { BotUi } from './bot-ui/bot-ui';
import { CreditRequests } from './credit-requests/credit-requests';
import { AdvisorDashboard } from './advisor-dashboard/advisor-dashboard';
import { Unauthorized } from './unauthorized/unauthorized';
import { Notifications } from './notifications/notifications';
import { roleGuard } from './guards/role.guard';

export const routes: Routes = [
  {
    path: 'accounts',
    component: Accounts
  },
  {
    path: 'bot',
    component: BotUi
  },
  {
    path: 'credit-requests',
    component: CreditRequests,
    canActivate: [roleGuard],
    data: { role: 'CLIENT' }
  },
  {
    path: 'notifications',
    component: Notifications,
    canActivate: [roleGuard],
    data: { role: 'CLIENT' }
  },
  {
    path: 'advisor-dashboard',
    component: AdvisorDashboard,
    canActivate: [roleGuard],
    data: { role: 'ADVISOR' }
  },
  {
    path: 'unauthorized',
    component: Unauthorized
  },
  {
    path: '',
    redirectTo: 'accounts',
    pathMatch: 'full'
  },
  {
    path: '**',
    redirectTo: 'accounts'
  }
];
