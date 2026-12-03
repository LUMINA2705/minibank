import { Injectable,inject } from "@angular/core";
import { HttpClient } from "@angular/common/http";
import { Observable } from "rxjs";
import { Account,Page } from "./account.model";


@Injectable({providedIn: 'root'})
export class AccountApi{

    private http =inject(HttpClient);

    list(): Observable<Page<Account>>{
        return this.http.get<Page<Account>>('/api/v1/accounts');
    }
    
}