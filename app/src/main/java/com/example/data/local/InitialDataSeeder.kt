package com.example.data.local

import com.example.data.local.dao.StoreDao
import com.example.data.local.entities.*

object InitialDataSeeder {
    suspend fun seedDatabase(dao: StoreDao) {
        // 1. Settings
        dao.updateSettings(
            StoreSettingsEntity(
                id = 1,
                storeName = "الصفا والإيمان",
                ownerName = "فرج عباس قويدح",
                phone = "01023456789",
                address = "محل جملة مواد غذائية ومشروبات وسناكس",
                currency = "ج.م",
                invoiceFooter = "شكرًا لتعاملكم مع الصفا والإيمان - نسعد بخدمتكم دائمًا",
                pinCode = "",
                isPinEnabled = false,
                isDarkTheme = false
            )
        )

        // 2. Sample Products
        val products = listOf(
            ProductEntity(
                name = "سكر أبيض معبأ (باكتة 10 كجم)",
                unit = "باكتة",
                buyPrice = 310.0,
                sellPrice = 340.0,
                stockQuantity = 45.0,
                minStockAlert = 10.0,
                supplierName = "شركة الإيمان للتوزيع",
                barcode = "6221001001",
                category = "مواد غذائية"
            ),
            ProductEntity(
                name = "أرز مصري عريض الحبة (شيكارة 25 كجم)",
                unit = "شيكارة",
                buyPrice = 720.0,
                sellPrice = 780.0,
                stockQuantity = 30.0,
                minStockAlert = 5.0,
                supplierName = "مضرب الدلتا للأرز",
                barcode = "6221001002",
                category = "مواد غذائية"
            ),
            ProductEntity(
                name = "زيت خليط قلية (كرتونة 12 زجاجة 800 مل)",
                unit = "كرتونة",
                buyPrice = 620.0,
                sellPrice = 670.0,
                stockQuantity = 22.0,
                minStockAlert = 6.0,
                supplierName = "الشركة الدولية للزيوت",
                barcode = "6221001003",
                category = "مواد غذائية"
            ),
            ProductEntity(
                name = "مكرونة الملكة 400 جم (كرتونة 20 كيس)",
                unit = "كرتونة",
                buyPrice = 250.0,
                sellPrice = 280.0,
                stockQuantity = 35.0,
                minStockAlert = 8.0,
                supplierName = "شركة الأهرام للمطاحن",
                barcode = "6221001004",
                category = "مواد غذائية"
            ),
            ProductEntity(
                name = "شاي العروسة ناعم 250 جم (كرتونة 12 باكو)",
                unit = "كرتونة",
                buyPrice = 580.0,
                sellPrice = 630.0,
                stockQuantity = 18.0,
                minStockAlert = 5.0,
                supplierName = "شركة بدوي للشاي",
                barcode = "6221001005",
                category = "مشروبات"
            ),
            ProductEntity(
                name = "سمن كريستال أصفر 1.5 كجم",
                unit = "علبة",
                buyPrice = 145.0,
                sellPrice = 165.0,
                stockQuantity = 40.0,
                minStockAlert = 10.0,
                supplierName = "الشركة الدولية للزيوت",
                barcode = "6221001006",
                category = "مواد غذائية"
            ),
            ProductEntity(
                name = "جبنة دومتي تتراباك 500 جم (كرتونة 27 علبة)",
                unit = "كرتونة",
                buyPrice = 810.0,
                sellPrice = 880.0,
                stockQuantity = 14.0,
                minStockAlert = 5.0,
                supplierName = "شركة دومتي للصناعات الغذائية",
                barcode = "6221001007",
                category = "مواد غذائية"
            ),
            ProductEntity(
                name = "تونة صن شاين مفتتة (كرتونة 24 علبة)",
                unit = "كرتونة",
                buyPrice = 960.0,
                sellPrice = 1060.0,
                stockQuantity = 3.0, // Low stock on purpose for testing alert
                minStockAlert = 5.0,
                supplierName = "شركة الوادي للأسماك",
                barcode = "6221001008",
                category = "مواد غذائية"
            ),
            ProductEntity(
                name = "كوكاكولا كانز 330 مل (كرتونة 24 كانز)",
                unit = "كرتونة",
                buyPrice = 280.0,
                sellPrice = 315.0,
                stockQuantity = 25.0,
                minStockAlert = 8.0,
                supplierName = "مصنع بيبسي وكوكاكولا",
                barcode = "6221001009",
                category = "مشروبات"
            ),
            ProductEntity(
                name = "عصير جهينة نكتار 200 مل (كرتونة 27 علبة)",
                unit = "كرتونة",
                buyPrice = 240.0,
                sellPrice = 270.0,
                stockQuantity = 2.0, // Low stock on purpose
                minStockAlert = 6.0,
                supplierName = "شركة جهينة للألبان",
                barcode = "6221001010",
                category = "مشروبات"
            ),
            ProductEntity(
                name = "شيبسي عائلي مشكل (كرتونة 24 كيس)",
                unit = "كرتونة",
                buyPrice = 210.0,
                sellPrice = 240.0,
                stockQuantity = 28.0,
                minStockAlert = 7.0,
                supplierName = "شركة شيبسي للصناعات",
                barcode = "6221001011",
                category = "سناكس"
            ),
            ProductEntity(
                name = "بسكويت أولكر بالتمر (علبة 12 باكو)",
                unit = "علبة",
                buyPrice = 90.0,
                sellPrice = 110.0,
                stockQuantity = 50.0,
                minStockAlert = 12.0,
                supplierName = "شركة أولكر مصر",
                barcode = "6221001012",
                category = "سناكس"
            )
        )
        products.forEach { dao.insertProduct(it) }

        // 3. Sample Customers
        val customers = listOf(
            CustomerEntity(
                name = "سوبر ماركت البركة (الحاج إبراهيم)",
                phone = "01098765432",
                address = "شارع الجمهورية - أمام المحطة",
                totalPurchases = 12400.0,
                totalPaid = 10000.0,
                totalDebt = 2400.0,
                notes = "عميل مميز يسدد أسبوعيًا"
            ),
            CustomerEntity(
                name = "بقالة الأمانة (أحمد عبد الله)",
                phone = "01123456789",
                address = "حي السلام - بجوار مسجد النور",
                totalPurchases = 8500.0,
                totalPaid = 7000.0,
                totalDebt = 1500.0,
                notes = "حساب نصف شهري"
            ),
            CustomerEntity(
                name = "كشك النور (محمود حسن)",
                phone = "01234567890",
                address = "ميدان الساعة",
                totalPurchases = 4200.0,
                totalPaid = 4200.0,
                totalDebt = 0.0,
                notes = "دفع نقدي فوري دائمًا"
            ),
            CustomerEntity(
                name = "هايبر المدينة (محمد فؤاد)",
                phone = "01555555555",
                address = "شارع الجيش الرئيسي",
                totalPurchases = 28600.0,
                totalPaid = 25000.0,
                totalDebt = 3600.0,
                notes = "مشتريات كميات كبيرة"
            )
        )
        val customerIds = customers.map { dao.insertCustomer(it) }

        // 4. Sample Suppliers
        val suppliers = listOf(
            SupplierEntity(
                name = "شركة الإيمان للتوزيع والتجارة",
                phone = "01011122233",
                company = "الإيمان جروب",
                totalPurchases = 45000.0,
                totalPaid = 40000.0,
                totalDebt = 5000.0,
                notes = "مورد السكر والسلع الاستهلاكية"
            ),
            SupplierEntity(
                name = "الشركة الدولية للزيوت والسمن",
                phone = "01122233344",
                company = "الدولية للصناعات",
                totalPurchases = 32000.0,
                totalPaid = 32000.0,
                totalDebt = 0.0,
                notes = "توريد زيوت وسمن كريستال"
            ),
            SupplierEntity(
                name = "شركة جهينة للألبان والمشروبات",
                phone = "01233344455",
                company = "جهينة",
                totalPurchases = 18000.0,
                totalPaid = 15000.0,
                totalDebt = 3000.0,
                notes = "عصائر وألبان"
            )
        )
        suppliers.forEach { dao.insertSupplier(it) }

        // 5. Sample Invoices for today & yesterday to show real dashboard values
        val now = System.currentTimeMillis()
        val oneDayMs = 24 * 60 * 60 * 1000L

        // Invoice 1: Today cash sale
        val inv1 = InvoiceEntity(
            invoiceNumber = "#000001",
            customerId = customerIds[2],
            customerName = "كشك النور (محمود حسن)",
            customerPhone = "01234567890",
            date = now - 2 * 60 * 60 * 1000L, // 2 hours ago
            totalAmount = 2125.0,
            paidAmount = 2125.0,
            remainingAmount = 0.0,
            totalCost = 1870.0,
            totalProfit = 255.0,
            paymentType = "CASH",
            status = "COMPLETED",
            notes = "تسليم فوري كشك"
        )
        val inv1Id = dao.insertInvoice(inv1)
        dao.insertInvoiceItems(
            listOf(
                InvoiceItemEntity(
                    invoiceId = inv1Id,
                    productId = 1,
                    productName = "سكر أبيض معبأ (باكتة 10 كجم)",
                    unit = "باكتة",
                    buyPrice = 310.0,
                    sellPrice = 340.0,
                    quantity = 2.0,
                    totalSell = 680.0,
                    totalCost = 620.0,
                    profit = 60.0
                ),
                InvoiceItemEntity(
                    invoiceId = inv1Id,
                    productId = 5,
                    productName = "شاي العروسة ناعم 250 جم (كرتونة 12 باكو)",
                    unit = "كرتونة",
                    buyPrice = 580.0,
                    sellPrice = 630.0,
                    quantity = 1.0,
                    totalSell = 630.0,
                    totalCost = 580.0,
                    profit = 50.0
                ),
                InvoiceItemEntity(
                    invoiceId = inv1Id,
                    productId = 9,
                    productName = "كوكاكولا كانز 330 مل (كرتونة 24 كانز)",
                    unit = "كرتونة",
                    buyPrice = 280.0,
                    sellPrice = 315.0,
                    quantity = 2.0,
                    totalSell = 630.0,
                    totalCost = 560.0,
                    profit = 70.0
                ),
                InvoiceItemEntity(
                    invoiceId = inv1Id,
                    productId = 11,
                    productName = "شيبسي عائلي مشكل (كرتونة 24 كيس)",
                    unit = "كرتونة",
                    buyPrice = 210.0,
                    sellPrice = 240.0,
                    quantity = 1.0,
                    totalSell = 240.0,
                    totalCost = 210.0,
                    profit = 30.0
                )
            )
        )

        // Invoice 2: Today partial/debt sale
        val inv2 = InvoiceEntity(
            invoiceNumber = "#000002",
            customerId = customerIds[0],
            customerName = "سوبر ماركت البركة (الحاج إبراهيم)",
            customerPhone = "01098765432",
            date = now - 1 * 60 * 60 * 1000L,
            totalAmount = 3730.0,
            paidAmount = 2000.0,
            remainingAmount = 1730.0,
            totalCost = 3380.0,
            totalProfit = 350.0,
            paymentType = "PARTIAL",
            status = "COMPLETED",
            notes = "متبقي 1730 ج.م على الحساب"
        )
        val inv2Id = dao.insertInvoice(inv2)
        dao.insertInvoiceItems(
            listOf(
                InvoiceItemEntity(
                    invoiceId = inv2Id,
                    productId = 2,
                    productName = "أرز مصري عريض الحبة (شيكارة 25 كجم)",
                    unit = "شيكارة",
                    buyPrice = 720.0,
                    sellPrice = 780.0,
                    quantity = 2.0,
                    totalSell = 1560.0,
                    totalCost = 1440.0,
                    profit = 120.0
                ),
                InvoiceItemEntity(
                    invoiceId = inv2Id,
                    productId = 3,
                    productName = "زيت خليط قلية (كرتونة 12 زجاجة 800 مل)",
                    unit = "كرتونة",
                    buyPrice = 620.0,
                    sellPrice = 670.0,
                    quantity = 2.0,
                    totalSell = 1340.0,
                    totalCost = 1240.0,
                    profit = 100.0
                ),
                InvoiceItemEntity(
                    invoiceId = inv2Id,
                    productId = 4,
                    productName = "مكرونة الملكة 400 جم (كرتونة 20 كيس)",
                    unit = "كرتونة",
                    buyPrice = 250.0,
                    sellPrice = 280.0,
                    quantity = 3.0,
                    totalSell = 840.0,
                    totalCost = 750.0,
                    profit = 90.0
                )
            )
        )

        // Invoice 3: Yesterday sale
        val inv3 = InvoiceEntity(
            invoiceNumber = "#000003",
            customerId = customerIds[1],
            customerName = "بقالة الأمانة (أحمد عبد الله)",
            customerPhone = "01123456789",
            date = now - oneDayMs,
            totalAmount = 2650.0,
            paidAmount = 2650.0,
            remainingAmount = 0.0,
            totalCost = 2390.0,
            totalProfit = 260.0,
            paymentType = "CASH",
            status = "COMPLETED",
            notes = "دفع كاش"
        )
        val inv3Id = dao.insertInvoice(inv3)
        dao.insertInvoiceItems(
            listOf(
                InvoiceItemEntity(
                    invoiceId = inv3Id,
                    productId = 7,
                    productName = "جبنة دومتي تتراباك 500 جم (كرتونة 27 علبة)",
                    unit = "كرتونة",
                    buyPrice = 810.0,
                    sellPrice = 880.0,
                    quantity = 2.0,
                    totalSell = 1760.0,
                    totalCost = 1620.0,
                    profit = 140.0
                ),
                InvoiceItemEntity(
                    invoiceId = inv3Id,
                    productId = 12,
                    productName = "بسكويت أولكر بالتمر (علبة 12 باكو)",
                    unit = "علبة",
                    buyPrice = 90.0,
                    sellPrice = 110.0,
                    quantity = 5.0,
                    totalSell = 550.0,
                    totalCost = 450.0,
                    profit = 100.0
                )
            )
        )

        // 6. Sample Expenses
        dao.insertExpense(
            ExpenseEntity(
                title = "فاتورة كهرباء المحل والمخزن",
                category = "كهرباء",
                amount = 450.0,
                date = now - 4 * 60 * 60 * 1000L,
                notes = "سداد كارت الكهرباء"
            )
        )
        dao.insertExpense(
            ExpenseEntity(
                title = "شراء أكياس تعبئة وكراتين شحن",
                category = "أكياس",
                amount = 180.0,
                date = now - 2 * 60 * 60 * 1000L,
                notes = "أكياس متينة سميكة"
            )
        )
    }
}
