package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun calculatesFamilyMemberReceiptItemSharesWithoutDoubleCounting() {
    val eggs = com.example.model.ReceiptLineItem(
      id = "egg1",
      name = "YUMURTA BEYAZ L BOY",
      quantity = 2.0,
      unit = "Adet",
      unitPrice = 42.50,
      totalPrice = 85.00,
      vatRate = 1.0,
      vatAmount = 0.84,
      assignments = listOf(
        com.example.model.ReceiptItemAssignment(memberName = "Ayşe", quantity = 1.0, amount = 42.50)
      )
    )
    val encoded = com.example.model.ReceiptLineItemCodec.encode(listOf(eggs))
    val tx = com.example.model.FinanceTransaction(
      kind = "EXPENSE",
      title = "Hakmar",
      amount = 949.14,
      currency = "TRY",
      amountTry = 949.14,
      lineItemsJson = encoded
    )
    assertEquals(1, tx.lineItemCount())
    assertEquals(1, tx.parsedLineItems().size)
    assertEquals(listOf("Ayşe"), tx.assignedLineItemMembers())
    val ayseShare = tx.familyMemberExpenseShareTry("Ayşe")
    val personalShare = tx.familyMemberExpenseShareTry("")
    assertEquals(42.50, ayseShare, 0.01)
    assertEquals(906.64, personalShare, 0.01)
    assertEquals(949.14, ayseShare + personalShare, 0.01)
  }

  @Test
  fun calculatesSelfAndFamilyLineItemSharesWithoutDoubleCounting() {
    val onion = com.example.model.ReceiptLineItem(
      id = "sogan",
      name = "SOGAN X1",
      quantity = 0.69,
      unit = "kg",
      unitPrice = 29.51,
      totalPrice = 20.36,
      vatRate = 1.0,
      vatAmount = 0.20,
      assignments = listOf(
        com.example.model.ReceiptItemAssignment(memberName = "Kendim", quantity = 0.69, amount = 20.36)
      )
    )
    val towel = com.example.model.ReceiptLineItem(
      id = "havlu",
      name = "TUVALET KAĞIDI",
      quantity = 1.0,
      unit = "Adet",
      unitPrice = 129.00,
      totalPrice = 129.00,
      vatRate = 20.0,
      vatAmount = 21.50,
      assignments = listOf(
        com.example.model.ReceiptItemAssignment(memberName = "Aile", quantity = 1.0, amount = 129.00)
      )
    )
    val tx = com.example.model.FinanceTransaction(
      kind = "EXPENSE",
      title = "BIM",
      amount = 200.00,
      currency = "TRY",
      amountTry = 200.00,
      familyMember = "Aile",
      lineItemsJson = com.example.model.ReceiptLineItemCodec.encode(listOf(onion, towel))
    )
    val selfShare = tx.familyMemberExpenseShareTry("")
    val familyShare = tx.familyMemberExpenseShareTry("Aile")
    assertEquals(20.36, selfShare, 0.01)
    assertEquals(179.64, familyShare, 0.01) // 129.00 explicit Aile + 50.64 remainder owned by Aile
    assertEquals(200.00, selfShare + familyShare, 0.01)
  }
}
