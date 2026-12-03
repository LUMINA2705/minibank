import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AccountList } from './accounts/account-list/account-list';


@Component({
  selector: 'app-root',
  imports: [RouterOutlet,AccountList],
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
}
