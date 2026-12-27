"""Writes fake vouchers, shaped like the real ones, to test the PDF import."""
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont
from reportlab.graphics.barcode.code128 import Code128Auto
from reportlab.lib.pagesizes import A4
from reportlab.lib.utils import ImageReader
from reportlab.pdfgen.canvas import Canvas

NUMBER = "0000000000000000018"
OTHER_NUMBER = "0000000000000000026"
WIDTH, HEIGHT = A4
CONDITIONS = ["Faux bon pour tester l'application. Il n'a aucune valeur."] * 7


def barcode(number):
    """A 1-bit image, 2 pixels per module and no margin."""
    code = Code128Auto(number)
    code.validate()
    code.encode()
    code.decompose()
    # Upper case letters are bars, lower case ones are spaces, A is 1 module.
    modules = "".join(
        ("0" if c.isupper() else "1") * (ord(c.upper()) - ord("A") + 1)
        for c in code.decomposed
    )
    image = Image.new("1", (len(modules), 1))
    image.putdata([int(module) for module in modules])
    return image.resize((2 * len(modules), 30))


def voucher(path, amounts=("100.00 €",), dates=("15/06/2027",),
            number=NUMBER, coded=None):
    pdf = Canvas(str(path), pagesize=A4)
    text = pdf.beginText(40, 300)
    text.setFont("Helvetica", 9)
    text.textLines(CONDITIONS)
    pdf.drawText(text)
    pdf.setFont("Helvetica-Bold", 50)
    for i, amount in enumerate(amounts):
        pdf.drawRightString(WIDTH - 40, 640 - 60 * i, amount)
    pdf.setFont("Helvetica", 12)
    for i, date in enumerate(dates):
        pdf.drawString(420, 540 - 20 * i, date)
    pdf.setFont("Helvetica", 17)
    pdf.drawCentredString(WIDTH / 2, 400, number)
    image = ImageReader(barcode(coded or number))
    pdf.drawImage(image, (WIDTH - 283) / 2, 420, 283, 57)
    pdf.setFont("Helvetica-Bold", 90)
    pdf.setFillGray(0.5, 0.3)
    pdf.translate(WIDTH / 2, HEIGHT / 2)
    pdf.rotate(55)
    pdf.drawCentredString(0, 0, "SPÉCIMEN")
    pdf.save()


def not_a_voucher(path):
    pdf = Canvas(str(path), pagesize=A4)
    pdf.drawString(40, 700, "SPÉCIMEN - Facture du 01/02/2026")
    pdf.drawString(40, 680, "Payée le 03/02/2026 : 12,00 € + 3,00 €")
    pdf.save()


def image_only(path):
    page = Image.new("L", (1240, 1754), 255)
    draw = ImageDraw.Draw(page)
    font = ImageFont.load_default(60)
    for y, line in ((200, "SPÉCIMEN"), (400, "100.00 €"), (600, "15/06/2027")):
        draw.text((300, y), line, 0, font)
    pdf = Canvas(str(path), pagesize=A4)
    pdf.drawImage(ImageReader(page), 0, 0, WIDTH, HEIGHT)
    pdf.save()


out = Path(sys.argv[1] if len(sys.argv) > 1 else "dummy-vouchers")
out.mkdir(parents=True, exist_ok=True)
voucher(out / "normal.pdf")
voucher(out / "other-amount.pdf", amounts=["42.50 €"], number=OTHER_NUMBER)
voucher(out / "duplicate-number.pdf", amounts=["20.00 €"])
voucher(out / "missing-amount.pdf", amounts=[])
voucher(out / "two-dates.pdf", dates=["15/06/2027", "30/09/2027"])
voucher(out / "barcode-differs.pdf", coded=OTHER_NUMBER)
not_a_voucher(out / "not-a-voucher.pdf")
image_only(out / "image-only.pdf")
