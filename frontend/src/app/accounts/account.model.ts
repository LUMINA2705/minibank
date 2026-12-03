export interface Account{
    id: String,
    accountNumber:String,
    customerId:String,
    type: 'SAVINGS' | 'CURRENT',
    status: 'ACTIVE' | 'FROZEN' | 'CLOSED',
    balance: number,
    currency : String,
    createdAt: string;   

}
export interface Page<T>{
    content: T[];   
    page: {
        size: number,
        number:number,
        totalElements:number,
        totalPages:number
    };
}