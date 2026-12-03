import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { AccountApi } from '../account-api';
import { Account } from '../account.model';

@Component({
  selector: 'app-account-list',
  imports: [CurrencyPipe, DatePipe],
  templateUrl: './account-list.html',
  styleUrl: './account-list.scss',
})

export class AccountList implements OnInit{

  private accountApi = inject(AccountApi);

  accounts = signal<Account[]>([]);
  loading = signal(true);
  error = signal<string | null>(null);

  ngOnInit(): void {
    this.accountApi.list().subscribe({
      next: (page) => {
        this.accounts.set(page.content);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Could not load accounts. Is the backend running?');
        this.loading.set(false);
      },
    });
  }

}