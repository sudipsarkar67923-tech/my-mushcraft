package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.IndianState
import com.example.model.MushroomVariety
import com.example.model.NewsCategory
import com.example.model.RetailSkuCategory
import com.example.model.UserRole

@Database(
    entities = [
        BatchCheckEntity::class,
        BatchLedgerEntity::class,
        QueuedAnalysisEntity::class,
        FlushBatchEntity::class,
        MilestoneAlertEntity::class,
        MarketListingEntity::class,
        RetailSkuEntity::class,
        MarketOrderEntity::class,
        KrishiNewsEntity::class,
        NetworkMemberEntity::class,
        VideoNoteEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun batchCheckDao(): BatchCheckDao
    abstract fun batchLedgerDao(): BatchLedgerDao
    abstract fun queuedAnalysisDao(): QueuedAnalysisDao
    abstract fun flushBatchDao(): FlushBatchDao
    abstract fun milestoneAlertDao(): MilestoneAlertDao
    abstract fun marketListingDao(): MarketListingDao
    abstract fun retailSkuDao(): RetailSkuDao
    abstract fun marketOrderDao(): MarketOrderDao
    abstract fun krishiNewsDao(): KrishiNewsDao
    abstract fun networkMemberDao(): NetworkMemberDao
    abstract fun videoNoteDao(): VideoNoteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mushroom_farm_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun ensurePrepopulated(db: AppDatabase) {
            if (db.retailSkuDao().countSkus() == 0) {
                val starterSkus = listOf(
                    RetailSkuEntity(
                        titleEn = "Fresh Oyster Mushroom Punnet",
                        titleBn = "তাজা ঝিনুক মাশরুম পানেট",
                        titleHi = "ताज़ा ऑयस्टर मशरूम पनेट",
                        categoryKey = RetailSkuCategory.FRESH_PUNNETS.name,
                        varietyKey = MushroomVariety.OYSTER.name,
                        packWeightLabel = "200g Punnet",
                        priceInr = 65.0,
                        inStock = true,
                        stockUnits = 40,
                        originDistrict = "Howrah",
                        originPinCode = "711101",
                        stateKey = IndianState.WEST_BENGAL.name,
                        farmerBatchCode = "MC-BATCH-01",
                        harvestDateLabel = "Harvested Today",
                        aiHealthScore = 94,
                        isFreshPerishable = true,
                        isPhotoVerified = true
                    ),
                    RetailSkuEntity(
                        titleEn = "Fresh Milky Mushroom Punnet",
                        titleBn = "তাজা মিল্কি মাশরুম পানেট",
                        titleHi = "ताज़ा मिल्की मशरूम पनेट",
                        categoryKey = RetailSkuCategory.FRESH_PUNNETS.name,
                        varietyKey = MushroomVariety.MILKY.name,
                        packWeightLabel = "250g Punnet",
                        priceInr = 90.0,
                        inStock = true,
                        stockUnits = 30,
                        originDistrict = "Hooghly",
                        originPinCode = "712101",
                        stateKey = IndianState.WEST_BENGAL.name,
                        farmerBatchCode = "MC-BATCH-02",
                        harvestDateLabel = "Harvested Today",
                        aiHealthScore = 92,
                        isFreshPerishable = true
                    ),
                    RetailSkuEntity(
                        titleEn = "Solan Fresh Button Mushroom Crate",
                        titleBn = "সোলান তাজা বাটন মাশরুম",
                        titleHi = "सोलन ताज़ा बटन मशरूम क्रेट",
                        categoryKey = RetailSkuCategory.BULK_RESTAURANT.name,
                        varietyKey = MushroomVariety.BUTTON.name,
                        packWeightLabel = "2 kg Crate",
                        priceInr = 440.0,
                        inStock = true,
                        stockUnits = 18,
                        originDistrict = "New Delhi NCR",
                        originPinCode = "110001",
                        stateKey = IndianState.DELHI_NCR.name,
                        farmerBatchCode = "MC-NCR-03",
                        harvestDateLabel = "Harvested Today",
                        aiHealthScore = 95,
                        isFreshPerishable = true
                    ),
                    RetailSkuEntity(
                        titleEn = "Sun-Dried Oyster & Shiitake Slices (All-India Courier)",
                        titleBn = "শুকনো ঝিনুক ও শিটাকে মাশরুম (সর্বভারতীয়)",
                        titleHi = "सूखा ऑयस्टर व शिताके मशरूम (अखिल भारतीय)",
                        categoryKey = RetailSkuCategory.DRIED_POWDER.name,
                        varietyKey = MushroomVariety.SHIITAKE.name,
                        packWeightLabel = "100g Vacuum Pack",
                        priceInr = 245.0,
                        inStock = true,
                        stockUnits = 55,
                        originDistrict = "Solan, HP",
                        originPinCode = "173212",
                        stateKey = IndianState.HIMACHAL_PRADESH.name,
                        farmerBatchCode = "MC-SOLAN-04",
                        harvestDateLabel = "ICAR Certified",
                        aiHealthScore = 97,
                        isFreshPerishable = false
                    ),
                    RetailSkuEntity(
                        titleEn = "Indian Spiced Mushroom Pickle (All-India Courier)",
                        titleBn = "মশলাদার মাশরুম আচার (সর্বভারতীয়)",
                        titleHi = "मसालेदार मशरूम अचार (पैन-इंडिया कूरियर)",
                        categoryKey = RetailSkuCategory.PICKLES.name,
                        varietyKey = MushroomVariety.MILKY.name,
                        packWeightLabel = "250g Glass Jar",
                        priceInr = 165.0,
                        inStock = true,
                        stockUnits = 40,
                        originDistrict = "Howrah",
                        originPinCode = "711101",
                        stateKey = IndianState.WEST_BENGAL.name,
                        farmerBatchCode = "MC-BATCH-05",
                        harvestDateLabel = "Small Batch",
                        aiHealthScore = 93,
                        isFreshPerishable = false
                    )
                )
                starterSkus.forEach { db.retailSkuDao().upsert(it) }
            }

            if (db.retailSkuDao().countSupplyKits() == 0) {
                val supplyKits = listOf(
                    RetailSkuEntity(
                        titleEn = "Spawn & ICAR Chemical Pasteurisation Kit (10kg)",
                        titleBn = "স্পন ও ICAR রাসায়নিক শোধন কিট (১০ কেজি)",
                        titleHi = "स्पॉन व ICAR रासायनिक शोधन किट (10 किलो)",
                        categoryKey = RetailSkuCategory.SUPPLY_KITS.name,
                        varietyKey = MushroomVariety.OYSTER.name,
                        packWeightLabel = "2kg Spawn + 250ml Formalin + 15g Carbendazim + 20 Bags",
                        priceInr = 599.0,
                        inStock = true,
                        stockUnits = 45,
                        originDistrict = "Howrah",
                        originPinCode = "711101",
                        stateKey = IndianState.WEST_BENGAL.name,
                        farmerBatchCode = "MC-KIT-ICAR",
                        harvestDateLabel = "1 Month Pro FREE",
                        aiHealthScore = 98,
                        isFreshPerishable = false
                    ),
                    RetailSkuEntity(
                        titleEn = "Organic Hot-Water Oyster & Shiitake Kit (10kg)",
                        titleBn = "জৈব ওয়েস্টার ও শিটাকে স্টার্টার কিট (১০ কেজি)",
                        titleHi = "जैविक ऑयस्टर व शिताके स्टार्टर किट (10 किलो)",
                        categoryKey = RetailSkuCategory.SUPPLY_KITS.name,
                        varietyKey = MushroomVariety.SHIITAKE.name,
                        packWeightLabel = "2kg Spawn + Lime + Spray Bottle + 20 Bags",
                        priceInr = 549.0,
                        inStock = true,
                        stockUnits = 35,
                        originDistrict = "Pune",
                        originPinCode = "411001",
                        stateKey = IndianState.MAHARASHTRA.name,
                        farmerBatchCode = "MC-KIT-ORG",
                        harvestDateLabel = "1 Month Pro FREE",
                        aiHealthScore = 97,
                        isFreshPerishable = false
                    )
                )
                supplyKits.forEach { db.retailSkuDao().upsert(it) }
            }

            if (db.krishiNewsDao().countNews() == 0) {
                val starterNews = listOf(
                    KrishiNewsEntity(
                        title = "MIDH Integrated Mushroom Unit Subsidy (40% National Grant)",
                        categoryKey = NewsCategory.GOVT_SUBSIDIES.name,
                        summary = "National Horticulture Board / MIDH supports low-cost mushroom sheds, spawn labs, and compost units up to ₹20 lakh project cost with 40% credit-linked back-ended subsidy across all states.",
                        dateLabel = "Ongoing 2026–27",
                        sourceName = "MIDH / NHB",
                        sourceUrl = "https://midh.gov.in",
                        stateKey = "ALL_INDIA"
                    ),
                    KrishiNewsEntity(
                        title = "ICAR-DMR Solan Mushroom Spawn & Shiitake Training Calendar",
                        categoryKey = NewsCategory.TRAINING_SEMINARS.name,
                        summary = "ICAR Directorate of Mushroom Research, Solan conducts monthly trainings on Button, Oyster, Milky, Paddy Straw, and Shiitake cultivation plus ICAR pasteurisation SOPs.",
                        dateLabel = "Monthly Batches",
                        sourceName = "ICAR-DMR Solan",
                        sourceUrl = "https://dmrsolan.icar.gov.in",
                        stateKey = IndianState.HIMACHAL_PRADESH.name
                    ),
                    KrishiNewsEntity(
                        title = "NABARD Rural Agri-Entrepreneurship & FPO Mushroom Loan",
                        categoryKey = NewsCategory.GOVT_SUBSIDIES.name,
                        summary = "Interest subvention and Agri-Infrastructure Fund (AIF) term loans for women SHGs, youth agri-preneurs, and FPOs across India.",
                        dateLabel = "Apply Anytime",
                        sourceName = "NABARD India",
                        sourceUrl = "https://www.nabard.org",
                        stateKey = "ALL_INDIA"
                    ),
                    KrishiNewsEntity(
                        title = "KVK West Bengal Practical Oyster & Milky Cultivation Workshop",
                        categoryKey = NewsCategory.TRAINING_SEMINARS.name,
                        summary = "3-day hands-on training on sterile paddy-straw pasteurisation, polythene bag spawning, and Trichoderma biosecurity at Ramakrishna Ashram KVK & Nimpith KVK.",
                        dateLabel = "Monthly Batches",
                        sourceName = "ICAR-ATARI Kolkata",
                        sourceUrl = "https://atari-kolkata.icar.gov.in",
                        stateKey = IndianState.WEST_BENGAL.name
                    ),
                    KrishiNewsEntity(
                        title = "Sonipat / Delhi NCR & Pune Button Mushroom Cluster Cold-Chain Aid",
                        categoryKey = NewsCategory.GOVT_SUBSIDIES.name,
                        summary = "State horticulture departments in Haryana, Delhi NCR & Maharashtra offer cooling unit and refrigerated van subsidies for commercial Button & Oyster clusters.",
                        dateLabel = "2026 State Quota",
                        sourceName = "State Horticulture",
                        sourceUrl = "https://nhb.gov.in",
                        stateKey = IndianState.DELHI_NCR.name
                    ),
                    KrishiNewsEntity(
                        title = "All-India HoReCa & Supermart Fresh & Dried Mushroom Buy-Back",
                        categoryKey = NewsCategory.PRIVATE_MARKET.name,
                        summary = "Verified aggregators in Kolkata, Delhi NCR, Pune, Bengaluru & Bhubaneswar procuring Grade-A punnets locally and sun-dried Shiitake/Oyster slices Pan-India.",
                        dateLabel = "Weekly Procurement",
                        sourceName = "e-NAM / Agri-Trade",
                        sourceUrl = "https://enam.gov.in",
                        stateKey = "ALL_INDIA"
                    )
                )
                db.krishiNewsDao().insertAll(starterNews)
            }

            if (db.networkMemberDao().countMembers() == 0) {
                val starterMembers = listOf(
                    NetworkMemberEntity(
                        displayName = "Subrata Mondal",
                        shopOrFarmName = "Shibpur GreenCap Mushroom Farm",
                        roleKey = UserRole.FARMER.name,
                        cityDistrict = "Howrah",
                        stateKey = IndianState.WEST_BENGAL.name,
                        pinCode = "711101",
                        phoneNumber = "+919830112210",
                        verifiedByMushCraft = true,
                        aiHealthRating = 95,
                        trustScorePct = 98,
                        completedDeliveries = 64,
                        stockOrDemandSummary = "18 kg/day Fresh Oyster & Milky • Batch QR Ready"
                    ),
                    NetworkMemberEntity(
                        displayName = "Ananya Chatterjee",
                        shopOrFarmName = "Bengal Fresh & HoReCa Aggregators",
                        roleKey = UserRole.SELLER.name,
                        cityDistrict = "Kolkata",
                        stateKey = IndianState.WEST_BENGAL.name,
                        pinCode = "700001",
                        phoneNumber = "+919831445592",
                        verifiedByMushCraft = true,
                        aiHealthRating = 94,
                        trustScorePct = 97,
                        completedDeliveries = 112,
                        stockOrDemandSummary = "Buying 50 kg/week Grade-A Oyster & Milky • Same-day pickup"
                    ),
                    NetworkMemberEntity(
                        displayName = "Hotel Sonar Bangla Kitchen",
                        shopOrFarmName = "Park Street & Salt Lake Culinary Procurement",
                        roleKey = UserRole.BUYER.name,
                        cityDistrict = "Kolkata",
                        stateKey = IndianState.WEST_BENGAL.name,
                        pinCode = "700016",
                        phoneNumber = "+919836778841",
                        verifiedByMushCraft = true,
                        aiHealthRating = 96,
                        trustScorePct = 99,
                        completedDeliveries = 49,
                        stockOrDemandSummary = "Needs 15 kg/week Fresh Oyster & Button • Instant UPI"
                    ),
                    NetworkMemberEntity(
                        displayName = "Rameshwar Halder",
                        shopOrFarmName = "Hooghly Agro Spawn & Compost Hub",
                        roleKey = UserRole.SELLER.name,
                        cityDistrict = "Chinsurah, Hooghly",
                        stateKey = IndianState.WEST_BENGAL.name,
                        pinCode = "712101",
                        phoneNumber = "+919432190814",
                        verifiedByMushCraft = true,
                        aiHealthRating = 92,
                        trustScorePct = 95,
                        completedDeliveries = 42,
                        stockOrDemandSummary = "ICAR Cold-Dip Spawn Kits & Wholesale Milky Crates"
                    ),
                    NetworkMemberEntity(
                        displayName = "Bikash Das",
                        shopOrFarmName = "Nadia Organic Volvariella Collective",
                        roleKey = UserRole.FARMER.name,
                        cityDistrict = "Krishnanagar, Nadia",
                        stateKey = IndianState.WEST_BENGAL.name,
                        pinCode = "741101",
                        phoneNumber = "+919733552109",
                        verifiedByMushCraft = true,
                        aiHealthRating = 91,
                        trustScorePct = 94,
                        completedDeliveries = 31,
                        stockOrDemandSummary = "Paddy Straw & Sun-Dried Oyster Bulk"
                    ),
                    NetworkMemberEntity(
                        displayName = "Satyajit Mohanty",
                        shopOrFarmName = "Kalinga Paddy Straw & Oyster Co-op",
                        roleKey = UserRole.FARMER.name,
                        cityDistrict = "Bhubaneswar",
                        stateKey = IndianState.ODISHA.name,
                        pinCode = "751001",
                        phoneNumber = "+919437008812",
                        verifiedByMushCraft = true,
                        aiHealthRating = 93,
                        trustScorePct = 96,
                        completedDeliveries = 37,
                        stockOrDemandSummary = "Volvariella Paddy Straw & Dried Mushroom Flakes"
                    ),
                    NetworkMemberEntity(
                        displayName = "Dr. Arvind Thakur",
                        shopOrFarmName = "Himalayan Shiitake & Button Seed Bank",
                        roleKey = UserRole.SELLER.name,
                        cityDistrict = "Solan",
                        stateKey = IndianState.HIMACHAL_PRADESH.name,
                        pinCode = "173212",
                        phoneNumber = "+919816224405",
                        verifiedByMushCraft = true,
                        aiHealthRating = 98,
                        trustScorePct = 99,
                        completedDeliveries = 148,
                        stockOrDemandSummary = "Pan-India Dried Shiitake, Spawn & Lab Cultures"
                    ),
                    NetworkMemberEntity(
                        displayName = "Vikram Deshmukh",
                        shopOrFarmName = "Sahyadri Bio-Shiitake & Milky Farm",
                        roleKey = UserRole.FARMER.name,
                        cityDistrict = "Pune",
                        stateKey = IndianState.MAHARASHTRA.name,
                        pinCode = "411001",
                        phoneNumber = "+919822003344",
                        verifiedByMushCraft = true,
                        aiHealthRating = 94,
                        trustScorePct = 96,
                        completedDeliveries = 53,
                        stockOrDemandSummary = "Fresh Milky & Vacuum-Dried Shiitake"
                    ),
                    NetworkMemberEntity(
                        displayName = "Metro Fresh Kitchens NCR",
                        shopOrFarmName = "Connaught Place & Gurugram Buyer Hub",
                        roleKey = UserRole.BUYER.name,
                        cityDistrict = "New Delhi",
                        stateKey = IndianState.DELHI_NCR.name,
                        pinCode = "110001",
                        phoneNumber = "+919811220099",
                        verifiedByMushCraft = true,
                        aiHealthRating = 95,
                        trustScorePct = 97,
                        completedDeliveries = 82,
                        stockOrDemandSummary = "Buying 40 kg/week Button & Dried Shiitake"
                    ),
                    NetworkMemberEntity(
                        displayName = "Nandini Gowda",
                        shopOrFarmName = "Deccan Gourmet Dried Fungi Buyer",
                        roleKey = UserRole.BUYER.name,
                        cityDistrict = "Bengaluru",
                        stateKey = IndianState.KARNATAKA.name,
                        pinCode = "560001",
                        phoneNumber = "+919900118877",
                        verifiedByMushCraft = true,
                        aiHealthRating = 94,
                        trustScorePct = 96,
                        completedDeliveries = 44,
                        stockOrDemandSummary = "Pan-India Dried Oyster Powder & Shiitake Contract"
                    )
                )
                db.networkMemberDao().insertAll(starterMembers)
            }
        }
    }
}
