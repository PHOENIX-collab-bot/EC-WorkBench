export interface DashboardMetrics {
  orderToday: number;
  salesToday: number;
  productOnSale: number;
  stockWarnCount: number;
  orderYesterday: number;
  salesYesterday: number;
  orderGrowthRate?: number;
  salesGrowthRate?: number;
  salesTarget: number;
  productOffSale: number;
  stockWarnings: DashboardStockWarning[];
}

export interface DashboardStockWarning {
  productId: number;
  productNo: string;
  productName: string;
  stockQuantity: number;
  stockWarnThreshold: number;
  status: number;
}
