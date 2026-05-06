#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
服务器租聘业务测试数据生成脚本（增强版）
生成用于RAG知识库测试的PDF、Word和Excel文档
包含更丰富的参数和更详细的内容
"""

import os
from datetime import datetime, timedelta
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.units import cm
from reportlab.lib.enums import TA_CENTER, TA_LEFT, TA_JUSTIFY
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle, PageBreak
from reportlab.lib import colors
from docx import Document
from docx.shared import Inches, Pt, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from openpyxl import Workbook
from openpyxl.styles import Font, Alignment, Border, Side, PatternFill
from openpyxl.utils import get_column_letter


class TestDataGenerator:
    def __init__(self, output_dir="output"):
        self.output_dir = output_dir
        os.makedirs(output_dir, exist_ok=True)
        
        self.company_name = "云端科技服务器租聘有限公司"
        self.company_address = "北京市海淀区中关村科技园区创新大厦18层"
        self.company_phone = "400-888-9999"
        self.company_email = "sales@cloudtech.com"
        
    def create_pdf_quotation(self, filename, quotation_data):
        """生成PDF格式报价单"""
        doc = SimpleDocTemplate(
            filename,
            pagesize=A4,
            rightMargin=2*cm,
            leftMargin=2*cm,
            topMargin=2*cm,
            bottomMargin=2*cm
        )
        
        styles = getSampleStyleSheet()
        
        title_style = ParagraphStyle(
            'CustomTitle',
            parent=styles['Heading1'],
            fontSize=18,
            alignment=TA_CENTER,
            spaceAfter=30,
            textColor=colors.HexColor('#2c3e50')
        )
        
        heading_style = ParagraphStyle(
            'CustomHeading',
            parent=styles['Heading2'],
            fontSize=14,
            spaceAfter=12,
            spaceBefore=20,
            textColor=colors.HexColor('#34495e')
        )
        
        body_style = ParagraphStyle(
            'CustomBody',
            parent=styles['Normal'],
            fontSize=10,
            alignment=TA_JUSTIFY,
            spaceAfter=8,
            leading=14
        )
        
        story = []
        
        story.append(Paragraph(f"{self.company_name}服务器租聘报价单", title_style))
        story.append(Spacer(1, 20))
        
        info_data = [
            ['报价单编号', quotation_data['quotation_no']],
            ['报价日期', quotation_data['date']],
            ['客户名称', quotation_data['customer_name']],
            ['联系人', quotation_data['contact_person']],
            ['联系电话', quotation_data['contact_phone']],
            ['有效期至', quotation_data['valid_until']],
        ]
        
        info_table = Table(info_data, colWidths=[4*cm, 10*cm])
        info_table.setStyle(TableStyle([
            ('BACKGROUND', (0, 0), (0, -1), colors.HexColor('#ecf0f1')),
            ('TEXTCOLOR', (0, 0), (-1, -1), colors.black),
            ('ALIGN', (0, 0), (-1, -1), 'LEFT'),
            ('FONTNAME', (0, 0), (-1, -1), 'Helvetica'),
            ('FONTSIZE', (0, 0), (-1, -1), 10),
            ('BOTTOMPADDING', (0, 0), (-1, -1), 8),
            ('TOPPADDING', (0, 0), (-1, -1), 8),
            ('GRID', (0, 0), (-1, -1), 0.5, colors.grey),
        ]))
        story.append(info_table)
        story.append(Spacer(1, 20))
        
        story.append(Paragraph("一、服务器配置方案", heading_style))
        
        server_data = [['序号', '服务器型号', 'CPU配置', '内存', '硬盘', '带宽', '月租金(元)', '数量', '小计(元)']]
        
        for idx, server in enumerate(quotation_data['servers'], 1):
            server_data.append([
                str(idx),
                server['model'],
                server['cpu'],
                server['memory'],
                server['storage'],
                server['bandwidth'],
                f"{server['price']:,.2f}",
                str(server['quantity']),
                f"{server['price'] * server['quantity']:,.2f}"
            ])
        
        server_table = Table(server_data, colWidths=[1*cm, 2.5*cm, 2.5*cm, 2*cm, 2*cm, 2*cm, 2.5*cm, 1.5*cm, 2.5*cm])
        server_table.setStyle(TableStyle([
            ('BACKGROUND', (0, 0), (-1, 0), colors.HexColor('#3498db')),
            ('TEXTCOLOR', (0, 0), (-1, 0), colors.whitesmoke),
            ('ALIGN', (0, 0), (-1, -1), 'CENTER'),
            ('FONTNAME', (0, 0), (-1, -1), 'Helvetica'),
            ('FONTSIZE', (0, 0), (-1, 0), 10),
            ('FONTSIZE', (0, 1), (-1, -1), 9),
            ('BOTTOMPADDING', (0, 0), (-1, -1), 8),
            ('TOPPADDING', (0, 0), (-1, -1), 8),
            ('GRID', (0, 0), (-1, -1), 0.5, colors.grey),
            ('ROWBACKGROUNDS', (0, 1), (-1, -1), [colors.white, colors.HexColor('#f8f9fa')]),
        ]))
        story.append(server_table)
        story.append(Spacer(1, 20))
        
        story.append(Paragraph("二、服务内容说明", heading_style))
        for item in quotation_data['service_items']:
            story.append(Paragraph(f"• {item}", body_style))
        
        story.append(Spacer(1, 15))
        story.append(Paragraph("三、价格明细", heading_style))
        
        price_data = [['项目', '金额(元)']]
        for key, value in quotation_data['price_breakdown'].items():
            price_data.append([key, f"¥{value:,.2f}"])
        
        price_table = Table(price_data, colWidths=[8*cm, 5*cm])
        price_table.setStyle(TableStyle([
            ('BACKGROUND', (0, 0), (-1, 0), colors.HexColor('#2ecc71')),
            ('TEXTCOLOR', (0, 0), (-1, 0), colors.whitesmoke),
            ('BACKGROUND', (0, -1), (-1, -1), colors.HexColor('#e74c3c')),
            ('TEXTCOLOR', (0, -1), (-1, -1), colors.whitesmoke),
            ('ALIGN', (1, 0), (1, -1), 'RIGHT'),
            ('FONTNAME', (0, 0), (-1, -1), 'Helvetica'),
            ('FONTSIZE', (0, 0), (-1, -1), 10),
            ('BOTTOMPADDING', (0, 0), (-1, -1), 8),
            ('TOPPADDING', (0, 0), (-1, -1), 8),
            ('GRID', (0, 0), (-1, -1), 0.5, colors.grey),
        ]))
        story.append(price_table)
        
        story.append(Spacer(1, 15))
        story.append(Paragraph("四、付款方式", heading_style))
        for item in quotation_data['payment_terms']:
            story.append(Paragraph(f"• {item}", body_style))
        
        story.append(Spacer(1, 15))
        story.append(Paragraph("五、服务保障", heading_style))
        for item in quotation_data['guarantees']:
            story.append(Paragraph(f"• {item}", body_style))
        
        story.append(Spacer(1, 15))
        story.append(Paragraph("六、技术支持", heading_style))
        story.append(Paragraph(f"技术支持热线：{self.company_phone}", body_style))
        story.append(Paragraph(f"技术支持邮箱：support@cloudtech.com", body_style))
        story.append(Paragraph("7×24小时在线技术支持，响应时间不超过30分钟", body_style))
        
        story.append(Spacer(1, 30))
        story.append(Paragraph("本报价单最终解释权归云端科技服务器租聘有限公司所有", body_style))
        story.append(Spacer(1, 20))
        story.append(Paragraph(f"报价日期：{quotation_data['date']}", body_style))
        story.append(Paragraph("销售经理：_______________", body_style))
        story.append(Paragraph("客户确认：_______________", body_style))
        
        doc.build(story)
        print(f"✓ 已生成PDF报价单: {filename}")
    
    def create_word_quotation(self, filename, quotation_data):
        """生成Word格式报价单"""
        doc = Document()
        
        title = doc.add_heading(f"{self.company_name}服务器租聘报价单", 0)
        title.alignment = WD_ALIGN_PARAGRAPH.CENTER
        
        doc.add_paragraph()
        
        info_table = doc.add_table(rows=6, cols=2)
        info_table.style = 'Table Grid'
        
        info_items = [
            ('报价单编号', quotation_data['quotation_no']),
            ('报价日期', quotation_data['date']),
            ('客户名称', quotation_data['customer_name']),
            ('联系人', quotation_data['contact_person']),
            ('联系电话', quotation_data['contact_phone']),
            ('有效期至', quotation_data['valid_until']),
        ]
        
        for idx, (label, value) in enumerate(info_items):
            info_table.rows[idx].cells[0].text = label
            info_table.rows[idx].cells[1].text = value
        
        doc.add_paragraph()
        doc.add_heading('一、服务器配置方案', level=1)
        
        server_table = doc.add_table(rows=len(quotation_data['servers'])+1, cols=9)
        server_table.style = 'Light Grid Accent 1'
        
        headers = ['序号', '服务器型号', 'CPU配置', '内存', '硬盘', '带宽', '月租金(元)', '数量', '小计(元)']
        for idx, header in enumerate(headers):
            server_table.rows[0].cells[idx].text = header
        
        for idx, server in enumerate(quotation_data['servers'], 1):
            server_table.rows[idx].cells[0].text = str(idx)
            server_table.rows[idx].cells[1].text = server['model']
            server_table.rows[idx].cells[2].text = server['cpu']
            server_table.rows[idx].cells[3].text = server['memory']
            server_table.rows[idx].cells[4].text = server['storage']
            server_table.rows[idx].cells[5].text = server['bandwidth']
            server_table.rows[idx].cells[6].text = f"{server['price']:,.2f}"
            server_table.rows[idx].cells[7].text = str(server['quantity'])
            server_table.rows[idx].cells[8].text = f"{server['price'] * server['quantity']:,.2f}"
        
        doc.add_paragraph()
        doc.add_heading('二、服务内容说明', level=1)
        for item in quotation_data['service_items']:
            doc.add_paragraph(item, style='List Bullet')
        
        doc.add_heading('三、价格明细', level=1)
        
        price_table = doc.add_table(rows=len(quotation_data['price_breakdown'])+1, cols=2)
        price_table.style = 'Light Grid Accent 1'
        price_table.rows[0].cells[0].text = '项目'
        price_table.rows[0].cells[1].text = '金额(元)'
        
        for idx, (key, value) in enumerate(quotation_data['price_breakdown'].items(), 1):
            price_table.rows[idx].cells[0].text = key
            price_table.rows[idx].cells[1].text = f"¥{value:,.2f}"
        
        doc.add_paragraph()
        doc.add_heading('四、付款方式', level=1)
        for item in quotation_data['payment_terms']:
            doc.add_paragraph(item, style='List Bullet')
        
        doc.add_heading('五、服务保障', level=1)
        for item in quotation_data['guarantees']:
            doc.add_paragraph(item, style='List Bullet')
        
        doc.add_heading('六、技术支持', level=1)
        doc.add_paragraph(f"技术支持热线：{self.company_phone}")
        doc.add_paragraph("技术支持邮箱：support@cloudtech.com")
        doc.add_paragraph("7×24小时在线技术支持，响应时间不超过30分钟")
        
        doc.add_paragraph()
        doc.add_paragraph("本报价单最终解释权归云端科技服务器租聘有限公司所有")
        doc.add_paragraph()
        doc.add_paragraph(f"报价日期：{quotation_data['date']}")
        doc.add_paragraph("销售经理：_______________")
        doc.add_paragraph("客户确认：_______________")
        
        doc.save(filename)
        print(f"✓ 已生成Word报价单: {filename}")
    
    def create_pdf_product_doc(self, filename, product_data):
        """生成PDF格式产品文档"""
        doc = SimpleDocTemplate(
            filename,
            pagesize=A4,
            rightMargin=2*cm,
            leftMargin=2*cm,
            topMargin=2*cm,
            bottomMargin=2*cm
        )
        
        styles = getSampleStyleSheet()
        
        title_style = ParagraphStyle(
            'CustomTitle',
            parent=styles['Heading1'],
            fontSize=20,
            alignment=TA_CENTER,
            spaceAfter=30,
            textColor=colors.HexColor('#2c3e50')
        )
        
        heading_style = ParagraphStyle(
            'CustomHeading',
            parent=styles['Heading2'],
            fontSize=14,
            spaceAfter=12,
            spaceBefore=20,
            textColor=colors.HexColor('#34495e')
        )
        
        subheading_style = ParagraphStyle(
            'CustomSubHeading',
            parent=styles['Heading3'],
            fontSize=12,
            spaceAfter=8,
            spaceBefore=12,
            textColor=colors.HexColor('#7f8c8d')
        )
        
        body_style = ParagraphStyle(
            'CustomBody',
            parent=styles['Normal'],
            fontSize=10,
            alignment=TA_JUSTIFY,
            spaceAfter=8,
            leading=14
        )
        
        story = []
        
        story.append(Paragraph(product_data['title'], title_style))
        story.append(Paragraph(f"版本：{product_data['version']} | 发布日期：{product_data['release_date']}", body_style))
        story.append(Spacer(1, 20))
        
        story.append(Paragraph("产品概述", heading_style))
        story.append(Paragraph(product_data['overview'], body_style))
        
        story.append(Paragraph("核心优势", heading_style))
        for advantage in product_data['advantages']:
            story.append(Paragraph(f"• {advantage}", body_style))
        
        story.append(Paragraph("产品系列", heading_style))
        for series in product_data['series']:
            story.append(Paragraph(series['name'], subheading_style))
            story.append(Paragraph(series['description'], body_style))
            
            spec_data = [['配置项', '规格']]
            for key, value in series['specs'].items():
                spec_data.append([key, value])
            
            spec_table = Table(spec_data, colWidths=[5*cm, 8*cm])
            spec_table.setStyle(TableStyle([
                ('BACKGROUND', (0, 0), (-1, 0), colors.HexColor('#3498db')),
                ('TEXTCOLOR', (0, 0), (-1, 0), colors.whitesmoke),
                ('ALIGN', (0, 0), (-1, -1), 'LEFT'),
                ('FONTNAME', (0, 0), (-1, -1), 'Helvetica'),
                ('FONTSIZE', (0, 0), (-1, -1), 9),
                ('BOTTOMPADDING', (0, 0), (-1, -1), 6),
                ('TOPPADDING', (0, 0), (-1, -1), 6),
                ('GRID', (0, 0), (-1, -1), 0.5, colors.grey),
            ]))
            story.append(spec_table)
            story.append(Spacer(1, 10))
        
        story.append(Paragraph("应用场景", heading_style))
        for scenario in product_data['scenarios']:
            story.append(Paragraph(f"• {scenario}", body_style))
        
        story.append(Paragraph("服务支持", heading_style))
        for support in product_data['support']:
            story.append(Paragraph(f"• {support}", body_style))
        
        story.append(Paragraph("技术架构", heading_style))
        story.append(Paragraph(product_data['architecture'], body_style))
        
        story.append(Paragraph("安全特性", heading_style))
        for security in product_data['security']:
            story.append(Paragraph(f"• {security}", body_style))
        
        story.append(Paragraph("性能指标", heading_style))
        
        perf_data = [['指标', '数值', '说明']]
        for metric in product_data['performance']:
            perf_data.append([metric['name'], metric['value'], metric['description']])
        
        perf_table = Table(perf_data, colWidths=[4*cm, 3*cm, 6*cm])
        perf_table.setStyle(TableStyle([
            ('BACKGROUND', (0, 0), (-1, 0), colors.HexColor('#2ecc71')),
            ('TEXTCOLOR', (0, 0), (-1, 0), colors.whitesmoke),
            ('ALIGN', (0, 0), (-1, -1), 'LEFT'),
            ('FONTNAME', (0, 0), (-1, -1), 'Helvetica'),
            ('FONTSIZE', (0, 0), (-1, -1), 9),
            ('BOTTOMPADDING', (0, 0), (-1, -1), 6),
            ('TOPPADDING', (0, 0), (-1, -1), 6),
            ('GRID', (0, 0), (-1, -1), 0.5, colors.grey),
        ]))
        story.append(perf_table)
        
        story.append(Spacer(1, 20))
        story.append(Paragraph("联系我们", heading_style))
        story.append(Paragraph(f"公司名称：{self.company_name}", body_style))
        story.append(Paragraph(f"公司地址：{self.company_address}", body_style))
        story.append(Paragraph(f"联系电话：{self.company_phone}", body_style))
        story.append(Paragraph(f"电子邮箱：{self.company_email}", body_style))
        
        doc.build(story)
        print(f"✓ 已生成PDF产品文档: {filename}")
    
    def create_word_product_doc(self, filename, product_data):
        """生成Word格式产品文档"""
        doc = Document()
        
        title = doc.add_heading(product_data['title'], 0)
        title.alignment = WD_ALIGN_PARAGRAPH.CENTER
        
        doc.add_paragraph(f"版本：{product_data['version']} | 发布日期：{product_data['release_date']}")
        doc.add_paragraph()
        
        doc.add_heading('产品概述', level=1)
        doc.add_paragraph(product_data['overview'])
        
        doc.add_heading('核心优势', level=1)
        for advantage in product_data['advantages']:
            doc.add_paragraph(advantage, style='List Bullet')
        
        doc.add_heading('产品系列', level=1)
        for series in product_data['series']:
            doc.add_heading(series['name'], level=2)
            doc.add_paragraph(series['description'])
            
            spec_table = doc.add_table(rows=len(series['specs'])+1, cols=2)
            spec_table.style = 'Light Grid Accent 1'
            spec_table.rows[0].cells[0].text = '配置项'
            spec_table.rows[0].cells[1].text = '规格'
            
            for idx, (key, value) in enumerate(series['specs'].items(), 1):
                spec_table.rows[idx].cells[0].text = key
                spec_table.rows[idx].cells[1].text = value
            
            doc.add_paragraph()
        
        doc.add_heading('应用场景', level=1)
        for scenario in product_data['scenarios']:
            doc.add_paragraph(scenario, style='List Bullet')
        
        doc.add_heading('服务支持', level=1)
        for support in product_data['support']:
            doc.add_paragraph(support, style='List Bullet')
        
        doc.add_heading('技术架构', level=1)
        doc.add_paragraph(product_data['architecture'])
        
        doc.add_heading('安全特性', level=1)
        for security in product_data['security']:
            doc.add_paragraph(security, style='List Bullet')
        
        doc.add_heading('性能指标', level=1)
        
        perf_table = doc.add_table(rows=len(product_data['performance'])+1, cols=3)
        perf_table.style = 'Light Grid Accent 1'
        perf_table.rows[0].cells[0].text = '指标'
        perf_table.rows[0].cells[1].text = '数值'
        perf_table.rows[0].cells[2].text = '说明'
        
        for idx, metric in enumerate(product_data['performance'], 1):
            perf_table.rows[idx].cells[0].text = metric['name']
            perf_table.rows[idx].cells[1].text = metric['value']
            perf_table.rows[idx].cells[2].text = metric['description']
        
        doc.add_paragraph()
        doc.add_heading('联系我们', level=1)
        doc.add_paragraph(f"公司名称：{self.company_name}")
        doc.add_paragraph(f"公司地址：{self.company_address}")
        doc.add_paragraph(f"联系电话：{self.company_phone}")
        doc.add_paragraph(f"电子邮箱：{self.company_email}")
        
        doc.save(filename)
        print(f"✓ 已生成Word产品文档: {filename}")
    
    def create_pdf_spec_doc(self, filename, spec_data):
        """生成PDF格式参数文档"""
        doc = SimpleDocTemplate(
            filename,
            pagesize=A4,
            rightMargin=2*cm,
            leftMargin=2*cm,
            topMargin=2*cm,
            bottomMargin=2*cm
        )
        
        styles = getSampleStyleSheet()
        
        title_style = ParagraphStyle(
            'CustomTitle',
            parent=styles['Heading1'],
            fontSize=20,
            alignment=TA_CENTER,
            spaceAfter=30,
            textColor=colors.HexColor('#2c3e50')
        )
        
        heading_style = ParagraphStyle(
            'CustomHeading',
            parent=styles['Heading2'],
            fontSize=14,
            spaceAfter=12,
            spaceBefore=20,
            textColor=colors.HexColor('#34495e')
        )
        
        body_style = ParagraphStyle(
            'CustomBody',
            parent=styles['Normal'],
            fontSize=10,
            alignment=TA_JUSTIFY,
            spaceAfter=8,
            leading=14
        )
        
        story = []
        
        story.append(Paragraph(spec_data['title'], title_style))
        story.append(Paragraph(f"文档编号：{spec_data['doc_no']} | 版本：{spec_data['version']} | 日期：{spec_data['date']}", body_style))
        story.append(Spacer(1, 20))
        
        story.append(Paragraph("文档说明", heading_style))
        story.append(Paragraph(spec_data['description'], body_style))
        
        for section in spec_data['sections']:
            story.append(Paragraph(section['title'], heading_style))
            
            if section['type'] == 'table':
                table_data = [section['headers']]
                for row in section['data']:
                    table_data.append(row)
                
                col_widths = [14*cm / len(section['headers'])] * len(section['headers'])
                
                table = Table(table_data, colWidths=col_widths)
                table.setStyle(TableStyle([
                    ('BACKGROUND', (0, 0), (-1, 0), colors.HexColor('#3498db')),
                    ('TEXTCOLOR', (0, 0), (-1, 0), colors.whitesmoke),
                    ('ALIGN', (0, 0), (-1, -1), 'CENTER'),
                    ('FONTNAME', (0, 0), (-1, -1), 'Helvetica'),
                    ('FONTSIZE', (0, 0), (-1, 0), 10),
                    ('FONTSIZE', (0, 1), (-1, -1), 9),
                    ('BOTTOMPADDING', (0, 0), (-1, -1), 6),
                    ('TOPPADDING', (0, 0), (-1, -1), 6),
                    ('GRID', (0, 0), (-1, -1), 0.5, colors.grey),
                    ('ROWBACKGROUNDS', (0, 1), (-1, -1), [colors.white, colors.HexColor('#f8f9fa')]),
                ]))
                story.append(table)
            elif section['type'] == 'list':
                for item in section['items']:
                    story.append(Paragraph(f"• {item}", body_style))
            elif section['type'] == 'text':
                story.append(Paragraph(section['content'], body_style))
            
            story.append(Spacer(1, 10))
        
        story.append(Paragraph("技术支持", heading_style))
        story.append(Paragraph(f"如有任何技术问题，请联系：{self.company_phone}", body_style))
        story.append(Paragraph(f"技术支持邮箱：support@cloudtech.com", body_style))
        
        doc.build(story)
        print(f"✓ 已生成PDF参数文档: {filename}")
    
    def create_word_spec_doc(self, filename, spec_data):
        """生成Word格式参数文档"""
        doc = Document()
        
        title = doc.add_heading(spec_data['title'], 0)
        title.alignment = WD_ALIGN_PARAGRAPH.CENTER
        
        doc.add_paragraph(f"文档编号：{spec_data['doc_no']} | 版本：{spec_data['version']} | 日期：{spec_data['date']}")
        doc.add_paragraph()
        
        doc.add_heading('文档说明', level=1)
        doc.add_paragraph(spec_data['description'])
        
        for section in spec_data['sections']:
            doc.add_heading(section['title'], level=1)
            
            if section['type'] == 'table':
                table = doc.add_table(rows=len(section['data'])+1, cols=len(section['headers']))
                table.style = 'Light Grid Accent 1'
                
                for idx, header in enumerate(section['headers']):
                    table.rows[0].cells[idx].text = header
                
                for row_idx, row_data in enumerate(section['data'], 1):
                    for col_idx, cell_data in enumerate(row_data):
                        table.rows[row_idx].cells[col_idx].text = str(cell_data)
                
                doc.add_paragraph()
            elif section['type'] == 'list':
                for item in section['items']:
                    doc.add_paragraph(item, style='List Bullet')
            elif section['type'] == 'text':
                doc.add_paragraph(section['content'])
        
        doc.add_heading('技术支持', level=1)
        doc.add_paragraph(f"如有任何技术问题，请联系：{self.company_phone}")
        doc.add_paragraph("技术支持邮箱：support@cloudtech.com")
        
        doc.save(filename)
        print(f"✓ 已生成Word参数文档: {filename}")
    
    def create_excel_quotation(self, filename, quotation_data):
        """生成Excel格式报价单"""
        wb = Workbook()
        ws = wb.active
        ws.title = "报价单"
        
        header_font = Font(bold=True, size=14, color="FFFFFF")
        header_fill = PatternFill(start_color="3498DB", end_color="3498DB", fill_type="solid")
        title_font = Font(bold=True, size=16)
        border = Border(
            left=Side(style='thin'),
            right=Side(style='thin'),
            top=Side(style='thin'),
            bottom=Side(style='thin')
        )
        
        ws.merge_cells('A1:I1')
        ws['A1'] = f"{self.company_name}服务器租聘报价单"
        ws['A1'].font = title_font
        ws['A1'].alignment = Alignment(horizontal='center', vertical='center')
        ws.row_dimensions[1].height = 30
        
        info_data = [
            ['报价单编号', quotation_data['quotation_no']],
            ['报价日期', quotation_data['date']],
            ['客户名称', quotation_data['customer_name']],
            ['联系人', quotation_data['contact_person']],
            ['联系电话', quotation_data['contact_phone']],
            ['有效期至', quotation_data['valid_until']],
        ]
        
        for idx, (label, value) in enumerate(info_data, start=3):
            ws[f'A{idx}'] = label
            ws[f'B{idx}'] = value
            ws[f'A{idx}'].font = Font(bold=True)
            ws[f'A{idx}'].fill = PatternFill(start_color="ECF0F1", end_color="ECF0F1", fill_type="solid")
            for col in ['A', 'B']:
                ws[f'{col}{idx}'].border = border
        
        row = 10
        ws[f'A{row}'] = "一、服务器配置方案"
        ws[f'A{row}'].font = Font(bold=True, size=12)
        row += 1
        
        server_headers = ['序号', '服务器型号', 'CPU配置', '内存', '硬盘', '带宽', '月租金(元)', '数量', '小计(元)']
        for col_idx, header in enumerate(server_headers, start=1):
            cell = ws.cell(row=row, column=col_idx, value=header)
            cell.font = header_font
            cell.fill = header_fill
            cell.alignment = Alignment(horizontal='center', vertical='center')
            cell.border = border
        
        for idx, server in enumerate(quotation_data['servers'], start=1):
            row += 1
            ws.cell(row=row, column=1, value=idx).border = border
            ws.cell(row=row, column=2, value=server['model']).border = border
            ws.cell(row=row, column=3, value=server['cpu']).border = border
            ws.cell(row=row, column=4, value=server['memory']).border = border
            ws.cell(row=row, column=5, value=server['storage']).border = border
            ws.cell(row=row, column=6, value=server['bandwidth']).border = border
            ws.cell(row=row, column=7, value=server['price']).border = border
            ws.cell(row=row, column=8, value=server['quantity']).border = border
            ws.cell(row=row, column=9, value=server['price'] * server['quantity']).border = border
            
            for col in range(1, 10):
                ws.cell(row=row, column=col).alignment = Alignment(horizontal='center', vertical='center')
        
        for col_idx in range(1, 10):
            ws.column_dimensions[get_column_letter(col_idx)].width = 15
        
        row += 2
        ws[f'A{row}'] = "二、服务内容说明"
        ws[f'A{row}'].font = Font(bold=True, size=12)
        row += 1
        for item in quotation_data['service_items']:
            ws[f'A{row}'] = f"• {item}"
            row += 1
        
        row += 1
        ws[f'A{row}'] = "三、价格明细"
        ws[f'A{row}'].font = Font(bold=True, size=12)
        row += 1
        
        price_headers = ['项目', '金额(元)']
        for col_idx, header in enumerate(price_headers, start=1):
            cell = ws.cell(row=row, column=col_idx, value=header)
            cell.font = header_font
            cell.fill = PatternFill(start_color="2ECC71", end_color="2ECC71", fill_type="solid")
            cell.border = border
        
        for key, value in quotation_data['price_breakdown'].items():
            row += 1
            ws.cell(row=row, column=1, value=key).border = border
            ws.cell(row=row, column=2, value=f"¥{value:,.2f}").border = border
            ws.cell(row=row, column=2).alignment = Alignment(horizontal='right')
            
            if key == '总计':
                for col in range(1, 3):
                    ws.cell(row=row, column=col).font = Font(bold=True, color="FFFFFF")
                    ws.cell(row=row, column=col).fill = PatternFill(start_color="E74C3C", end_color="E74C3C", fill_type="solid")
        
        row += 2
        ws[f'A{row}'] = "四、付款方式"
        ws[f'A{row}'].font = Font(bold=True, size=12)
        row += 1
        for item in quotation_data['payment_terms']:
            ws[f'A{row}'] = f"• {item}"
            row += 1
        
        row += 1
        ws[f'A{row}'] = "五、服务保障"
        ws[f'A{row}'].font = Font(bold=True, size=12)
        row += 1
        for item in quotation_data['guarantees']:
            ws[f'A{row}'] = f"• {item}"
            row += 1
        
        row += 2
        ws[f'A{row}'] = "本报价单最终解释权归云端科技服务器租聘有限公司所有"
        row += 2
        ws[f'A{row}'] = f"报价日期：{quotation_data['date']}"
        row += 1
        ws[f'A{row}'] = "销售经理：_______________"
        row += 1
        ws[f'A{row}'] = "客户确认：_______________"
        
        wb.save(filename)
        print(f"✓ 已生成Excel报价单: {filename}")
    
    def create_excel_spec_doc(self, filename, spec_data):
        """生成Excel格式参数文档"""
        wb = Workbook()
        ws = wb.active
        ws.title = spec_data['title'][:31]
        
        title_font = Font(bold=True, size=16)
        header_font = Font(bold=True, size=11, color="FFFFFF")
        header_fill = PatternFill(start_color="3498DB", end_color="3498DB", fill_type="solid")
        border = Border(
            left=Side(style='thin'),
            right=Side(style='thin'),
            top=Side(style='thin'),
            bottom=Side(style='thin')
        )
        
        ws.merge_cells('A1:H1')
        ws['A1'] = spec_data['title']
        ws['A1'].font = title_font
        ws['A1'].alignment = Alignment(horizontal='center', vertical='center')
        ws.row_dimensions[1].height = 30
        
        ws['A2'] = f"文档编号：{spec_data['doc_no']} | 版本：{spec_data['version']} | 日期：{spec_data['date']}"
        ws['A2'].font = Font(italic=True)
        
        row = 4
        ws[f'A{row}'] = "文档说明"
        ws[f'A{row}'].font = Font(bold=True, size=12)
        row += 1
        ws[f'A{row}'] = spec_data['description']
        ws.merge_cells(f'A{row}:H{row}')
        ws[f'A{row}'].alignment = Alignment(wrap_text=True)
        ws.row_dimensions[row].height = 40
        
        for section in spec_data['sections']:
            row += 2
            ws[f'A{row}'] = section['title']
            ws[f'A{row}'].font = Font(bold=True, size=12)
            row += 1
            
            if section['type'] == 'table':
                for col_idx, header in enumerate(section['headers'], start=1):
                    cell = ws.cell(row=row, column=col_idx, value=header)
                    cell.font = header_font
                    cell.fill = header_fill
                    cell.alignment = Alignment(horizontal='center', vertical='center')
                    cell.border = border
                
                for row_data in section['data']:
                    row += 1
                    for col_idx, cell_data in enumerate(row_data, start=1):
                        cell = ws.cell(row=row, column=col_idx, value=str(cell_data))
                        cell.border = border
                        cell.alignment = Alignment(horizontal='center', vertical='center', wrap_text=True)
                
                for col_idx in range(1, len(section['headers']) + 1):
                    ws.column_dimensions[get_column_letter(col_idx)].width = 15
                
            elif section['type'] == 'list':
                for item in section['items']:
                    ws[f'A{row}'] = f"• {item}"
                    row += 1
            
            elif section['type'] == 'text':
                ws[f'A{row}'] = section['content']
                ws.merge_cells(f'A{row}:H{row}')
                ws[f'A{row}'].alignment = Alignment(wrap_text=True)
                ws.row_dimensions[row].height = 60
        
        row += 2
        ws[f'A{row}'] = "技术支持"
        ws[f'A{row}'].font = Font(bold=True, size=12)
        row += 1
        ws[f'A{row}'] = f"如有任何技术问题，请联系：{self.company_phone}"
        row += 1
        ws[f'A{row}'] = "技术支持邮箱：support@cloudtech.com"
        
        wb.save(filename)
        print(f"✓ 已生成Excel参数文档: {filename}")
    
    def generate_quotation_data_1(self):
        """生成报价单数据1 - 企业级服务器方案（增强版，包含15种服务器配置）"""
        servers = [
            {
                'model': 'CloudTech-E3-1230',
                'cpu': 'Intel Xeon E3-1230 v6 (4核8线程)',
                'memory': '16GB DDR4',
                'storage': '500GB SSD',
                'bandwidth': '20Mbps独享',
                'price': 2999.00,
                'quantity': 2
            },
            {
                'model': 'CloudTech-E3-1270',
                'cpu': 'Intel Xeon E3-1270 v6 (4核8线程)',
                'memory': '32GB DDR4',
                'storage': '1TB SSD',
                'bandwidth': '50Mbps独享',
                'price': 3999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-E5-2650',
                'cpu': 'Intel Xeon E5-2650 v4 (12核24线程)',
                'memory': '64GB DDR4 ECC',
                'storage': '2TB SSD',
                'bandwidth': '100Mbps独享',
                'price': 7999.00,
                'quantity': 2
            },
            {
                'model': 'CloudTech-E5-2680',
                'cpu': 'Intel Xeon E5-2680 v4 (14核28线程)',
                'memory': '64GB DDR4 ECC',
                'storage': '2TB SSD + 4TB HDD',
                'bandwidth': '100Mbps独享',
                'price': 8999.00,
                'quantity': 2
            },
            {
                'model': 'CloudTech-E5-2690',
                'cpu': 'Intel Xeon E5-2690 v4 (16核32线程)',
                'memory': '128GB DDR4 ECC',
                'storage': '4TB SSD + 8TB HDD',
                'bandwidth': '200Mbps独享',
                'price': 12999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-E5-2697',
                'cpu': 'Intel Xeon E5-2697 v4 (18核36线程)',
                'memory': '128GB DDR4 ECC',
                'storage': '4TB NVMe SSD',
                'bandwidth': '200Mbps独享',
                'price': 14999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Silver-4210',
                'cpu': 'Intel Xeon Silver 4210 (10核20线程)',
                'memory': '64GB DDR4 ECC',
                'storage': '2TB NVMe SSD',
                'bandwidth': '100Mbps独享',
                'price': 9999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Silver-4216',
                'cpu': 'Intel Xeon Silver 4216 (16核32线程)',
                'memory': '128GB DDR4 ECC',
                'storage': '4TB NVMe SSD',
                'bandwidth': '200Mbps独享',
                'price': 13999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Gold-6230',
                'cpu': 'Intel Xeon Gold 6230 (20核40线程)',
                'memory': '192GB DDR4 ECC',
                'storage': '8TB NVMe SSD',
                'bandwidth': '300Mbps独享',
                'price': 17999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Gold-6248',
                'cpu': 'Intel Xeon Gold 6248 (20核40线程)',
                'memory': '256GB DDR4 ECC',
                'storage': '8TB NVMe SSD',
                'bandwidth': '500Mbps独享',
                'price': 18999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Gold-6252',
                'cpu': 'Intel Xeon Gold 6252 (24核48线程)',
                'memory': '256GB DDR4 ECC',
                'storage': '8TB NVMe SSD + 16TB HDD',
                'bandwidth': '500Mbps独享',
                'price': 21999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Gold-6348',
                'cpu': 'Intel Xeon Gold 6348 (28核56线程)',
                'memory': '384GB DDR4 ECC',
                'storage': '16TB NVMe SSD',
                'bandwidth': '1Gbps独享',
                'price': 28999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Platinum-8280',
                'cpu': 'Intel Xeon Platinum 8280 (28核56线程)',
                'memory': '512GB DDR4 ECC',
                'storage': '16TB NVMe SSD + 32TB HDD',
                'bandwidth': '1Gbps独享',
                'price': 35999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Platinum-8380',
                'cpu': 'Intel Xeon Platinum 8380 (40核80线程)',
                'memory': '1TB DDR4 ECC',
                'storage': '32TB NVMe SSD',
                'bandwidth': '10Gbps独享',
                'price': 49999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-EPYC-7763',
                'cpu': 'AMD EPYC 7763 (64核128线程)',
                'memory': '1TB DDR4 ECC',
                'storage': '32TB NVMe SSD',
                'bandwidth': '10Gbps独享',
                'price': 54999.00,
                'quantity': 1
            },
        ]
        
        server_total = sum(s['price'] * s['quantity'] for s in servers)
        
        return {
            'quotation_no': 'QT-2026-001',
            'date': datetime.now().strftime('%Y-%m-%d'),
            'customer_name': '北京创新科技有限公司',
            'contact_person': '张经理',
            'contact_phone': '138-0000-1111',
            'valid_until': (datetime.now() + timedelta(days=30)).strftime('%Y-%m-%d'),
            'servers': servers,
            'service_items': [
                '7×24小时技术支持服务，响应时间不超过30分钟',
                '每月免费数据备份服务，保留最近30天备份数据',
                'DDoS防护服务，防护能力500Gbps',
                '系统安全加固和漏洞扫描服务',
                '免费操作系统安装和基础环境配置',
                '硬件故障4小时快速更换服务',
                '网络流量监控和异常告警服务',
                '定期性能优化建议报告',
                '免费SSL证书申请和配置服务',
                '数据库性能调优服务',
                '应用部署和迁移支持服务',
                '安全审计和合规检查服务',
                '容量规划和扩容建议服务',
                '灾难恢复演练服务（每季度一次）',
                'VIP专属技术顾问一对一服务'
            ],
            'price_breakdown': {
                '服务器租聘费用（15台）': server_total,
                '网络带宽费用': 8500.00,
                '技术支持服务费': 5000.00,
                '数据备份服务费': 3500.00,
                '安全防护服务费': 6000.00,
                'SSL证书服务费': 1500.00,
                '数据库优化服务费': 2500.00,
                '应用迁移服务费': 3000.00,
                '安全审计服务费': 2000.00,
                '容量规划服务费': 1500.00,
                '灾难恢复服务费': 2500.00,
                'VIP顾问服务费': 5000.00,
                '小计': server_total + 41000.00,
                '税费(6%)': (server_total + 41000.00) * 0.06,
                '总计': (server_total + 41000.00) * 1.06,
            },
            'payment_terms': [
                '预付款：合同签订后支付总金额的50%',
                '尾款：服务器部署完成验收合格后支付剩余50%',
                '付款方式：银行转账或支付宝/微信支付',
                '发票类型：增值税专用发票（6%）',
                '付款周期：按季度付款可享受5%折扣，按年付款可享受10%折扣',
                '支持分期付款：首付30%，剩余分6期支付（需支付3%手续费）',
                '支持信用账期：合作满6个月可申请30天账期',
                '支持押金抵扣：老客户可用押金抵扣部分费用'
            ],
            'guarantees': [
                '服务可用性承诺：99.9% SLA保障',
                '网络稳定性承诺：网络中断不超过4小时/月',
                '数据安全承诺：多重备份机制，数据不丢失',
                '硬件保障：所有硬件设备均为全新正品，享受原厂质保',
                '退款保障：服务不满意可在7天内申请全额退款',
                '升级保障：租聘期间可随时升级配置，差价按实际使用天数计算',
                '降级保障：租聘期间可申请降级配置，退还差价',
                '迁移保障：提供免费迁移服务，确保业务平滑过渡',
                '培训保障：提供免费技术培训，确保客户能够独立运维',
                '响应保障：紧急故障2小时内到达现场',
                '赔偿保障：超出SLA承诺，按故障时长赔偿',
                '续费保障：续费可享受老客户专属折扣'
            ]
        }
    
    def generate_quotation_data_2(self):
        """生成报价单数据2 - 中小企业入门方案（增强版，包含10种服务器配置）"""
        servers = [
            {
                'model': 'CloudTech-E3-1220',
                'cpu': 'Intel Xeon E3-1220 v6 (4核4线程)',
                'memory': '8GB DDR4',
                'storage': '240GB SSD',
                'bandwidth': '10Mbps独享',
                'price': 1999.00,
                'quantity': 2
            },
            {
                'model': 'CloudTech-E3-1230',
                'cpu': 'Intel Xeon E3-1230 v6 (4核8线程)',
                'memory': '16GB DDR4',
                'storage': '500GB SSD',
                'bandwidth': '20Mbps独享',
                'price': 2999.00,
                'quantity': 2
            },
            {
                'model': 'CloudTech-E3-1270',
                'cpu': 'Intel Xeon E3-1270 v6 (4核8线程)',
                'memory': '32GB DDR4',
                'storage': '1TB SSD',
                'bandwidth': '50Mbps独享',
                'price': 3999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-E5-2620',
                'cpu': 'Intel Xeon E5-2620 v4 (8核16线程)',
                'memory': '32GB DDR4 ECC',
                'storage': '1TB SSD',
                'bandwidth': '50Mbps独享',
                'price': 5999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-E5-2640',
                'cpu': 'Intel Xeon E5-2640 v4 (10核20线程)',
                'memory': '64GB DDR4 ECC',
                'storage': '2TB SSD',
                'bandwidth': '100Mbps独享',
                'price': 7499.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-E5-2650',
                'cpu': 'Intel Xeon E5-2650 v4 (12核24线程)',
                'memory': '64GB DDR4 ECC',
                'storage': '2TB SSD',
                'bandwidth': '100Mbps独享',
                'price': 7999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Silver-4110',
                'cpu': 'Intel Xeon Silver 4110 (8核16线程)',
                'memory': '32GB DDR4 ECC',
                'storage': '1TB NVMe SSD',
                'bandwidth': '100Mbps独享',
                'price': 6999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Silver-4114',
                'cpu': 'Intel Xeon Silver 4114 (10核20线程)',
                'memory': '64GB DDR4 ECC',
                'storage': '2TB NVMe SSD',
                'bandwidth': '100Mbps独享',
                'price': 8999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Silver-4210',
                'cpu': 'Intel Xeon Silver 4210 (10核20线程)',
                'memory': '64GB DDR4 ECC',
                'storage': '2TB NVMe SSD',
                'bandwidth': '100Mbps独享',
                'price': 9999.00,
                'quantity': 1
            },
            {
                'model': 'CloudTech-Gold-6130',
                'cpu': 'Intel Xeon Gold 6130 (16核32线程)',
                'memory': '128GB DDR4 ECC',
                'storage': '4TB NVMe SSD',
                'bandwidth': '200Mbps独享',
                'price': 14999.00,
                'quantity': 1
            },
        ]
        
        server_total = sum(s['price'] * s['quantity'] for s in servers)
        
        return {
            'quotation_no': 'QT-2026-002',
            'date': datetime.now().strftime('%Y-%m-%d'),
            'customer_name': '上海互联网创业公司',
            'contact_person': '李总监',
            'contact_phone': '139-0000-2222',
            'valid_until': (datetime.now() + timedelta(days=30)).strftime('%Y-%m-%d'),
            'servers': servers,
            'service_items': [
                '5×8小时技术支持服务（工作日9:00-18:00）',
                '每周免费数据备份服务，保留最近7天备份数据',
                '基础DDoS防护服务，防护能力50Gbps',
                '免费操作系统安装和基础环境配置',
                '硬件故障24小时更换服务',
                '网络流量监控服务',
                '免费SSL证书申请服务',
                '基础安全加固服务',
                '性能监控和告警服务',
                '月度运营报告服务'
            ],
            'price_breakdown': {
                '服务器租聘费用（12台）': server_total,
                '网络带宽费用': 2500.00,
                '技术支持服务费': 1500.00,
                '数据备份服务费': 800.00,
                '安全防护服务费': 1200.00,
                'SSL证书服务费': 500.00,
                '性能监控服务费': 600.00,
                '运营报告服务费': 400.00,
                '小计': server_total + 7500.00,
                '税费(6%)': (server_total + 7500.00) * 0.06,
                '总计': (server_total + 7500.00) * 1.06,
            },
            'payment_terms': [
                '预付款：合同签订后支付总金额的50%',
                '尾款：服务器部署完成验收合格后支付剩余50%',
                '付款方式：银行转账或支付宝/微信支付',
                '发票类型：增值税普通发票或专用发票（6%）',
                '付款周期：按月付款，支持灵活调整',
                '支持季度付款：可享受3%折扣',
                '支持半年付款：可享受5%折扣',
                '支持年付：可享受8%折扣'
            ],
            'guarantees': [
                '服务可用性承诺：99.5% SLA保障',
                '网络稳定性承诺：网络中断不超过8小时/月',
                '数据安全承诺：每周备份，数据不丢失',
                '硬件保障：所有硬件设备均为全新正品，享受原厂质保',
                '升级保障：租聘期间可随时升级配置，差价按实际使用天数计算',
                '弹性扩容：业务增长时可快速增加服务器数量',
                '迁移支持：提供免费迁移指导服务',
                '培训支持：提供免费在线培训课程',
                '响应保障：工作日故障4小时内响应',
                '续费优惠：续费可享受老客户专属折扣'
            ]
        }
    
    def generate_product_data_1(self):
        """生成产品文档数据1 - 高性能计算服务器（增强版，包含5个产品系列）"""
        return {
            'title': 'CloudTech高性能计算服务器产品手册',
            'version': 'V2.0',
            'release_date': '2026-04-01',
            'overview': 'CloudTech高性能计算服务器系列专为大数据处理、人工智能训练、科学计算等高负载场景设计。采用最新一代Intel Xeon处理器和NVIDIA GPU加速卡，提供卓越的计算性能和能效比。支持多种操作系统和开发环境，满足不同行业客户的计算需求。产品线涵盖从入门级到旗舰级的完整解决方案，可根据业务需求灵活选择和扩展。',
            'advantages': [
                '超强计算能力：支持多路CPU并行计算，单机最高可达80核160线程',
                'GPU加速支持：可选配NVIDIA A100/A800/H100 GPU，加速AI训练和推理',
                '高速互联：支持InfiniBand HDR 200Gbps高速网络，降低通信延迟',
                '大容量内存：最高支持6TB DDR4 ECC内存，满足大规模数据处理需求',
                '智能散热：液冷+风冷混合散热系统，PUE<1.2',
                '高可靠性：冗余电源、热插拔硬盘、ECC内存纠错',
                '灵活扩展：支持在线扩容，无需停机',
                '智能管理：BMC远程管理，支持IPMI 2.0标准',
                '安全可靠：TPM 2.0安全芯片，支持安全启动',
                '绿色节能：80Plus Titanium认证电源，能效比高达96%'
            ],
            'series': [
                {
                    'name': 'CloudTech HPC-1000系列（入门级）',
                    'description': '适合中小规模科学计算和数据分析场景，性价比优异。支持基础AI推理和模型训练，满足初创企业和研究机构的需求。',
                    'specs': {
                        'CPU': 'Intel Xeon Silver 4210R (10核20线程) × 2',
                        '内存': '128GB DDR4 ECC (可扩展至1TB)',
                        '存储': '2TB NVMe SSD + 8TB HDD',
                        '网络': '25Gbps以太网 × 2',
                        'GPU': '可选配NVIDIA T4 × 2',
                        '电源': '800W 1+1冗余电源',
                        '尺寸': '2U机架式',
                        '散热': '智能风冷散热',
                        '扩展槽': 'PCIe 3.0 × 6',
                        '硬盘位': '2.5寸 × 8 + 3.5寸 × 4'
                    }
                },
                {
                    'name': 'CloudTech HPC-2000系列（标准级）',
                    'description': '适合中等规模AI训练和深度学习场景，性能均衡。支持多卡GPU并行训练，适合中型企业和研究机构。',
                    'specs': {
                        'CPU': 'Intel Xeon Gold 6230 (20核40线程) × 2',
                        '内存': '256GB DDR4 ECC (可扩展至2TB)',
                        '存储': '4TB NVMe SSD + 16TB HDD',
                        '网络': '50Gbps以太网 × 2 + InfiniBand EDR',
                        'GPU': 'NVIDIA A10 × 4',
                        '电源': '1600W 1+1冗余电源',
                        '尺寸': '4U机架式',
                        '散热': '液冷+风冷混合散热',
                        '扩展槽': 'PCIe 4.0 × 8',
                        '硬盘位': '2.5寸 × 10 + 3.5寸 × 6'
                    }
                },
                {
                    'name': 'CloudTech HPC-3000系列（专业级）',
                    'description': '适合大规模AI训练和深度学习场景，性能强劲。支持高速互联和多节点集群，适合大型企业和AI实验室。',
                    'specs': {
                        'CPU': 'Intel Xeon Gold 6248R (24核48线程) × 2',
                        '内存': '512GB DDR4 ECC (可扩展至3TB)',
                        '存储': '8TB NVMe SSD + 16TB HDD',
                        '网络': '100Gbps以太网 × 2 + InfiniBand HDR',
                        'GPU': 'NVIDIA A100 80GB × 4',
                        '电源': '2000W 2+1冗余电源',
                        '尺寸': '4U机架式',
                        '散热': '液冷+风冷混合散热',
                        '扩展槽': 'PCIe 4.0 × 10',
                        '硬盘位': '2.5寸 × 12 + 3.5寸 × 8'
                    }
                },
                {
                    'name': 'CloudTech HPC-4000系列（高级级）',
                    'description': '适合超大规模AI训练和高性能计算场景，极致性能。支持多节点高速互联，适合超算中心和大型AI实验室。',
                    'specs': {
                        'CPU': 'Intel Xeon Platinum 8360Y (24核48线程) × 2',
                        '内存': '1TB DDR4 ECC (可扩展至4TB)',
                        '存储': '16TB NVMe SSD + 32TB HDD',
                        '网络': '200Gbps以太网 × 4 + InfiniBand HDR × 2',
                        'GPU': 'NVIDIA A100 80GB × 6',
                        '电源': '2400W 3+1冗余电源',
                        '尺寸': '6U机架式',
                        '散热': '液冷+风冷混合散热',
                        '扩展槽': 'PCIe 4.0 × 12',
                        '硬盘位': '2.5寸 × 16 + 3.5寸 × 10'
                    }
                },
                {
                    'name': 'CloudTech HPC-5000系列（旗舰级）',
                    'description': '适合超大规模AI训练和高性能计算场景，极致性能。支持下一代AI模型训练，适合国家级超算中心和顶级AI实验室。',
                    'specs': {
                        'CPU': 'Intel Xeon Platinum 8380 (40核80线程) × 2',
                        '内存': '2TB DDR4 ECC (可扩展至6TB)',
                        '存储': '16TB NVMe SSD + 32TB HDD',
                        '网络': '200Gbps以太网 × 4 + InfiniBand HDR × 2',
                        'GPU': 'NVIDIA A100 80GB × 8 或 H100 × 4',
                        '电源': '3000W 3+1冗余电源',
                        '尺寸': '6U机架式',
                        '散热': '液冷+风冷混合散热',
                        '扩展槽': 'PCIe 5.0 × 16',
                        '硬盘位': '2.5寸 × 24 + 3.5寸 × 12'
                    }
                }
            ],
            'scenarios': [
                '人工智能训练：支持TensorFlow、PyTorch等主流框架，加速模型训练',
                '深度学习推理：高吞吐量推理服务，支持在线和离线推理',
                '科学计算：气象预报、基因测序、药物研发等高性能计算场景',
                '大数据分析：TB级数据处理，支持Spark、Hadoop等大数据平台',
                '视频处理：4K/8K视频编码、转码、渲染加速',
                '金融建模：量化交易、风险分析、蒙特卡洛模拟',
                '生物信息：基因组分析、蛋白质折叠预测',
                '物理模拟：流体力学、电磁场仿真',
                '气象预报：数值天气预报、气候模拟',
                '工程仿真：CAD/CAE仿真、有限元分析'
            ],
            'support': [
                '7×24小时技术支持热线：400-888-9999',
                '专属技术顾问一对一服务',
                '远程协助和现场支持',
                '定期性能优化建议',
                '免费培训和技术文档',
                '社区论坛和知识库支持',
                '在线工单系统',
                '定期巡检服务',
                '紧急故障快速响应',
                '容量规划咨询服务'
            ],
            'architecture': 'CloudTech高性能计算服务器采用模块化设计，支持灵活配置。核心架构包括：计算模块（CPU+GPU）、存储模块（NVMe SSD+HDD）、网络模块（高速以太网+InfiniBand）、管理模块（BMC远程管理）。所有模块支持热插拔，便于维护和升级。系统支持主流操作系统：CentOS、Ubuntu、Windows Server、VMware ESXi等。支持容器化部署：Docker、Kubernetes、Singularity等。',
            'security': [
                '硬件级安全：TPM 2.0安全芯片，支持安全启动',
                '数据加密：支持全盘加密和文件级加密',
                '访问控制：基于角色的访问控制（RBAC）',
                '审计日志：完整的操作审计和日志记录',
                '网络安全：防火墙、入侵检测、DDoS防护',
                '合规认证：通过ISO 27001、等保三级认证',
                '固件安全：UEFI Secure Boot',
                '供应链安全：硬件来源可追溯',
                '数据销毁：支持安全数据擦除',
                '漏洞管理：定期安全补丁更新'
            ],
            'performance': [
                {'name': 'CPU计算性能', 'value': '15.2 TFLOPS', 'description': '双路Xeon Platinum 8380峰值性能'},
                {'name': 'GPU计算性能', 'value': '312 TFLOPS', 'description': '8×NVIDIA A100 FP32性能'},
                {'name': '内存带宽', 'value': '204.8 GB/s', 'description': 'DDR4-3200八通道带宽'},
                {'name': '存储IOPS', 'value': '1,000,000+', 'description': 'NVMe SSD随机读写IOPS'},
                {'name': '网络带宽', 'value': '800 Gbps', 'description': '总网络带宽（以太网+InfiniBand）'},
                {'name': '能效比', 'value': '45 GFLOPS/W', 'description': '单位功耗计算性能'},
                {'name': '延迟', 'value': '< 1μs', 'description': 'InfiniBand HDR网络延迟'},
                {'name': '扩展性', 'value': '1000+节点', 'description': '支持的最大集群节点数'},
                {'name': '可用性', 'value': '99.999%', 'description': '年度可用性SLA'},
                {'name': 'MTBF', 'value': '100,000小时', 'description': '平均无故障时间'}
            ]
        }
    
    def generate_product_data_2(self):
        """生成产品文档数据2 - 云服务器产品（增强版，包含5个实例类型）"""
        return {
            'title': 'CloudTech云服务器产品手册',
            'version': 'V1.5',
            'release_date': '2026-03-15',
            'overview': 'CloudTech云服务器系列为企业和个人用户提供弹性、可靠、安全的云计算服务。基于KVM虚拟化技术，支持快速部署和弹性伸缩，满足Web应用、数据库、开发测试等多种业务场景。提供丰富的操作系统镜像和应用镜像，开箱即用。支持按需付费和包年包月两种计费模式，灵活选择。',
            'advantages': [
                '弹性伸缩：支持分钟级创建、扩容、缩容，按需付费',
                '高可用性：多可用区部署，自动故障迁移，SLA 99.95%',
                '安全可靠：VPC网络隔离、安全组、DDoS防护',
                '简单易用：Web控制台、API、CLI多种管理方式',
                '丰富镜像：提供100+操作系统和应用镜像',
                '成本优化：支持包年包月和按量计费，灵活选择',
                '快速部署：分钟级创建，秒级启动',
                '灵活配置：支持自定义CPU、内存、存储配置',
                '多地域部署：覆盖全国主要城市和海外地区',
                '混合云支持：支持与本地数据中心互联'
            ],
            'series': [
                {
                    'name': '通用型实例（S系列）',
                    'description': '适合Web应用、中小型数据库、企业办公等场景，性价比高。CPU与内存比例为1:2至1:4，满足大多数应用需求。',
                    'specs': {
                        'CPU': 'Intel Xeon E5-2680 v4 (2.4GHz)',
                        '内存': '1:2至1:4 CPU内存比',
                        '存储': '高性能云盘/SSD云盘',
                        '网络': '支持IPv4/IPv6双栈',
                        '规格范围': '1核1G至64核256G',
                        '适用场景': 'Web服务器、应用服务器、中小型数据库',
                        '网络带宽': '最高10Gbps',
                        '存储IOPS': '最高50,000',
                        '最大网卡数': '8块',
                        '最大云盘数': '16块'
                    }
                },
                {
                    'name': '计算优化型实例（C系列）',
                    'description': '适合高性能计算、科学计算、游戏服务器等场景，CPU性能强劲。CPU与内存比例为1:2，提供更高的计算能力。',
                    'specs': {
                        'CPU': 'Intel Xeon Gold 6248 (2.5GHz)',
                        '内存': '1:2 CPU内存比',
                        '存储': 'NVMe SSD本地盘',
                        '网络': '25Gbps网络带宽',
                        '规格范围': '2核4G至96核192G',
                        '适用场景': 'HPC、游戏服务器、视频编码',
                        '网络带宽': '最高25Gbps',
                        '存储IOPS': '最高200,000',
                        '最大网卡数': '16块',
                        '最大云盘数': '24块'
                    }
                },
                {
                    'name': '内存优化型实例（M系列）',
                    'description': '适合大型数据库、内存数据库、大数据分析等场景，内存容量大。CPU与内存比例为1:8，提供更大的内存空间。',
                    'specs': {
                        'CPU': 'Intel Xeon Platinum 8380 (2.3GHz)',
                        '内存': '1:8 CPU内存比',
                        '存储': '大容量SSD云盘',
                        '网络': '50Gbps网络带宽',
                        '规格范围': '2核16G至128核1024G',
                        '适用场景': 'Redis、MongoDB、大数据分析',
                        '网络带宽': '最高50Gbps',
                        '存储IOPS': '最高100,000',
                        '最大网卡数': '16块',
                        '最大云盘数': '32块'
                    }
                },
                {
                    'name': '存储优化型实例（D系列）',
                    'description': '适合大数据处理、数据仓库、日志分析等场景，存储性能强。配备大容量本地NVMe SSD，提供超高的存储IOPS。',
                    'specs': {
                        'CPU': 'Intel Xeon Gold 6330 (2.0GHz)',
                        '内存': '1:4 CPU内存比',
                        '存储': '大容量NVMe SSD本地盘',
                        '网络': '25Gbps网络带宽',
                        '规格范围': '4核16G至64核256G',
                        '适用场景': '大数据处理、数据仓库、日志分析',
                        '网络带宽': '最高25Gbps',
                        '存储IOPS': '最高500,000',
                        '最大网卡数': '8块',
                        '最大云盘数': '16块'
                    }
                },
                {
                    'name': 'GPU实例（G系列）',
                    'description': '适合AI训练、深度学习、图形渲染等场景，配备高性能GPU。支持NVIDIA A100、A10、T4等多种GPU型号。',
                    'specs': {
                        'CPU': 'Intel Xeon Gold 6348 (2.6GHz)',
                        '内存': '1:4 CPU内存比',
                        '存储': 'NVMe SSD本地盘',
                        '网络': '100Gbps网络带宽',
                        'GPU': 'NVIDIA A100/A10/T4',
                        '规格范围': '4核16G至64核512G',
                        '适用场景': 'AI训练、深度学习、图形渲染',
                        '网络带宽': '最高100Gbps',
                        '存储IOPS': '最高300,000',
                        '最大网卡数': '16块',
                        '最大云盘数': '24块'
                    }
                }
            ],
            'scenarios': [
                'Web应用：部署网站、博客、电商系统',
                '数据库：MySQL、PostgreSQL、MongoDB等数据库服务',
                '开发测试：快速搭建开发、测试、预发布环境',
                '微服务：部署Spring Cloud、Kubernetes等微服务架构',
                '大数据：Hadoop、Spark大数据处理平台',
                '游戏服务器：多人在线游戏、游戏后端服务',
                'AI训练：深度学习模型训练、推理服务',
                '视频处理：视频编码、转码、直播服务',
                '企业办公：OA系统、ERP系统、CRM系统',
                '科学计算：数值模拟、数据分析'
            ],
            'support': [
                '在线文档和教程：docs.cloudtech.com',
                '工单系统：7×24小时响应',
                '社区论坛：bbs.cloudtech.com',
                'API文档：api.cloudtech.com',
                'SDK支持：Python、Java、Go、Node.js',
                '免费试用：新用户可申请1个月免费试用',
                '在线客服：工作日9:00-21:00',
                '电话支持：400-888-9999',
                '技术博客：blog.cloudtech.com',
                '培训课程：learn.cloudtech.com'
            ],
            'architecture': 'CloudTech云服务器基于KVM虚拟化技术，采用分布式存储架构。计算节点采用高性能服务器，存储节点采用分布式存储系统，网络采用SDN软件定义网络。支持热迁移、快照、镜像等高级功能。管理平台提供Web控制台、RESTful API、命令行工具等多种管理方式。支持混合云架构，可与本地数据中心无缝集成。',
            'security': [
                '网络隔离：VPC虚拟私有云，自定义网段和路由',
                '访问控制：安全组规则，精细化的网络访问控制',
                '数据加密：云盘加密，传输加密',
                '身份认证：支持AccessKey、RAM角色',
                '安全审计：操作日志、访问日志',
                '合规认证：ISO 27001、SOC 2、等保三级',
                '漏洞扫描：定期安全扫描和修复',
                '入侵检测：实时入侵检测和防护',
                '备份恢复：自动备份和快速恢复',
                '安全加固：操作系统和应用安全加固'
            ],
            'performance': [
                {'name': 'CPU性能', 'value': '3.0 GHz', 'description': '基础频率，支持睿频加速'},
                {'name': '网络带宽', 'value': '最高100 Gbps', 'description': '内网带宽，支持高速互联'},
                {'name': '存储性能', 'value': '500,000 IOPS', 'description': 'NVMe SSD随机读写性能'},
                {'name': '创建速度', 'value': '< 60秒', 'description': '从创建到可用的时间'},
                {'name': '可用性', 'value': '99.95%', 'description': 'SLA服务可用性承诺'},
                {'name': '快照速度', 'value': '< 5分钟', 'description': '创建快照时间（100GB）'},
                {'name': '迁移速度', 'value': '< 10分钟', 'description': '热迁移时间（100GB内存）'},
                {'name': '启动速度', 'value': '< 30秒', 'description': '实例启动时间'},
                {'name': '扩容速度', 'value': '< 5分钟', 'description': '在线扩容时间'},
                {'name': '备份速度', 'value': '< 10分钟', 'description': '自动备份时间（100GB）'}
            ]
        }
    
    def generate_spec_data_1(self):
        """生成参数文档数据1 - 服务器硬件参数（增强版，包含15个参数表）"""
        return {
            'title': 'CloudTech服务器硬件技术参数手册',
            'doc_no': 'SPEC-HW-2026-001',
            'version': 'V3.0',
            'date': datetime.now().strftime('%Y-%m-%d'),
            'description': '本文档详细说明了CloudTech服务器租聘服务所提供的各类服务器硬件技术参数，包括处理器、内存、存储、网络、GPU、电源、散热、机箱等关键组件的规格和性能指标，供客户在选购和配置服务器时参考。',
            'sections': [
                {
                    'title': '处理器（CPU）参数',
                    'type': 'table',
                    'headers': ['型号', '核心数', '线程数', '基础频率', '睿频频率', '缓存', 'TDP', '适用场景'],
                    'data': [
                        ['Xeon E3-1220 v6', '4', '4', '3.0GHz', '3.5GHz', '8MB', '80W', '入门级Web服务'],
                        ['Xeon E3-1230 v6', '4', '8', '3.5GHz', '3.9GHz', '8MB', '80W', '中小型应用'],
                        ['Xeon E3-1270 v6', '4', '8', '3.8GHz', '4.2GHz', '8MB', '80W', '中型应用'],
                        ['Xeon E5-2620 v4', '8', '16', '2.1GHz', '3.0GHz', '20MB', '85W', '企业级应用'],
                        ['Xeon E5-2640 v4', '10', '20', '2.4GHz', '3.4GHz', '25MB', '90W', '企业级应用'],
                        ['Xeon E5-2650 v4', '12', '24', '2.2GHz', '2.9GHz', '30MB', '105W', '高性能计算'],
                        ['Xeon E5-2680 v4', '14', '28', '2.4GHz', '3.3GHz', '35MB', '120W', '高性能计算'],
                        ['Xeon E5-2690 v4', '16', '32', '2.6GHz', '3.5GHz', '40MB', '135W', '高性能计算'],
                        ['Xeon E5-2697 v4', '18', '36', '2.3GHz', '3.6GHz', '45MB', '145W', '高性能计算'],
                        ['Xeon Silver 4110', '8', '16', '2.1GHz', '3.0GHz', '11MB', '85W', '企业级应用'],
                        ['Xeon Silver 4114', '10', '20', '2.2GHz', '3.0GHz', '13.75MB', '85W', '企业级应用'],
                        ['Xeon Silver 4210', '10', '20', '2.2GHz', '3.2GHz', '13.75MB', '85W', '企业级应用'],
                        ['Xeon Silver 4216', '16', '32', '2.1GHz', '3.0GHz', '22MB', '100W', '企业级应用'],
                        ['Xeon Gold 6130', '16', '32', '2.1GHz', '3.7GHz', '22MB', '125W', '高性能计算'],
                        ['Xeon Gold 6230', '20', '40', '2.1GHz', '3.9GHz', '27.5MB', '125W', '高性能计算'],
                        ['Xeon Gold 6248', '20', '40', '2.5GHz', '3.9GHz', '27.5MB', '150W', 'AI训练'],
                        ['Xeon Gold 6252', '24', '48', '2.1GHz', '3.9GHz', '35.75MB', '150W', 'AI训练'],
                        ['Xeon Gold 6348', '28', '56', '2.6GHz', '3.5GHz', '42MB', '235W', 'AI训练'],
                        ['Xeon Platinum 8280', '28', '56', '2.7GHz', '4.0GHz', '38.5MB', '205W', '超大规模计算'],
                        ['Xeon Platinum 8380', '40', '80', '2.3GHz', '3.4GHz', '60MB', '270W', '超大规模计算'],
                        ['AMD EPYC 7763', '64', '128', '2.45GHz', '3.5GHz', '256MB', '280W', '超大规模计算'],
                    ]
                },
                {
                    'title': '内存（RAM）参数',
                    'type': 'table',
                    'headers': ['类型', '频率', '容量', '通道数', 'ECC', '适用服务器'],
                    'data': [
                        ['DDR4-2133', '2133MHz', '8GB/16GB', '双通道', '是', 'E3系列'],
                        ['DDR4-2400', '2400MHz', '16GB/32GB', '双通道', '是', 'E3系列'],
                        ['DDR4-2666', '2666MHz', '32GB/64GB', '四通道', '是', 'E5系列'],
                        ['DDR4-2933', '2933MHz', '64GB/128GB', '六通道', '是', 'Silver系列'],
                        ['DDR4-3200', '3200MHz', '128GB/256GB', '八通道', '是', 'Gold系列'],
                        ['DDR4-3200', '3200MHz', '256GB/512GB', '八通道', '是', 'Platinum系列'],
                        ['DDR4-3200', '3200MHz', '512GB/1TB', '八通道', '是', 'EPYC系列'],
                        ['DDR5-4800', '4800MHz', '256GB/512GB', '八通道', '是', '新一代服务器'],
                        ['DDR5-5600', '5600MHz', '512GB/1TB', '八通道', '是', '新一代服务器'],
                    ]
                },
                {
                    'title': '存储参数 - 机械硬盘（HDD）',
                    'type': 'table',
                    'headers': ['类型', '接口', '容量', '转速', '读取速度', '写入速度', '适用场景'],
                    'data': [
                        ['SATA HDD', 'SATA 3.0', '1TB', '7200RPM', '150MB/s', '140MB/s', '冷数据存储'],
                        ['SATA HDD', 'SATA 3.0', '2TB', '7200RPM', '180MB/s', '170MB/s', '冷数据存储'],
                        ['SATA HDD', 'SATA 3.0', '4TB', '7200RPM', '200MB/s', '190MB/s', '冷数据存储'],
                        ['SATA HDD', 'SATA 3.0', '8TB', '7200RPM', '220MB/s', '210MB/s', '冷数据存储'],
                        ['SATA HDD', 'SATA 3.0', '16TB', '7200RPM', '250MB/s', '240MB/s', '冷数据存储'],
                        ['SAS HDD', 'SAS 12G', '1TB', '10000RPM', '200MB/s', '190MB/s', '企业级存储'],
                        ['SAS HDD', 'SAS 12G', '2TB', '10000RPM', '220MB/s', '210MB/s', '企业级存储'],
                        ['SAS HDD', 'SAS 12G', '4TB', '10000RPM', '240MB/s', '230MB/s', '企业级存储'],
                        ['SAS HDD', 'SAS 12G', '1TB', '15000RPM', '250MB/s', '240MB/s', '高性能存储'],
                        ['SAS HDD', 'SAS 12G', '2TB', '15000RPM', '260MB/s', '250MB/s', '高性能存储'],
                    ]
                },
                {
                    'title': '存储参数 - 固态硬盘（SSD）',
                    'type': 'table',
                    'headers': ['类型', '接口', '容量', '读取速度', '写入速度', 'IOPS', '适用场景'],
                    'data': [
                        ['SATA SSD', 'SATA 3.0', '240GB', '550MB/s', '520MB/s', '80,000', '一般应用'],
                        ['SATA SSD', 'SATA 3.0', '480GB', '560MB/s', '530MB/s', '85,000', '一般应用'],
                        ['SATA SSD', 'SATA 3.0', '960GB', '560MB/s', '530MB/s', '90,000', '一般应用'],
                        ['SATA SSD', 'SATA 3.0', '1.92TB', '560MB/s', '530MB/s', '95,000', '一般应用'],
                        ['SATA SSD', 'SATA 3.0', '3.84TB', '560MB/s', '530MB/s', '100,000', '一般应用'],
                        ['NVMe SSD', 'PCIe 3.0', '256GB', '3500MB/s', '3000MB/s', '300,000', '高性能应用'],
                        ['NVMe SSD', 'PCIe 3.0', '512GB', '3500MB/s', '3200MB/s', '400,000', '高性能应用'],
                        ['NVMe SSD', 'PCIe 3.0', '1TB', '3500MB/s', '3300MB/s', '500,000', '高性能应用'],
                        ['NVMe SSD', 'PCIe 3.0', '2TB', '3500MB/s', '3300MB/s', '550,000', '高性能应用'],
                        ['NVMe SSD', 'PCIe 3.0', '4TB', '3500MB/s', '3300MB/s', '600,000', '高性能应用'],
                        ['NVMe SSD', 'PCIe 4.0', '512GB', '7000MB/s', '6000MB/s', '800,000', '极致性能'],
                        ['NVMe SSD', 'PCIe 4.0', '1TB', '7000MB/s', '6500MB/s', '900,000', '极致性能'],
                        ['NVMe SSD', 'PCIe 4.0', '2TB', '7000MB/s', '6800MB/s', '1,000,000', '极致性能'],
                        ['NVMe SSD', 'PCIe 4.0', '4TB', '7000MB/s', '6800MB/s', '1,100,000', '极致性能'],
                        ['NVMe SSD', 'PCIe 4.0', '8TB', '7000MB/s', '6800MB/s', '1,200,000', '极致性能'],
                    ]
                },
                {
                    'title': '网络参数 - 以太网',
                    'type': 'table',
                    'headers': ['类型', '速率', '接口', '协议支持', '适用场景'],
                    'data': [
                        ['千兆以太网', '1Gbps', 'RJ45', 'TCP/IP, VLAN', '普通Web服务'],
                        ['千兆以太网', '1Gbps', 'RJ45 × 2', 'TCP/IP, VLAN, Bonding', '高可用Web服务'],
                        ['万兆以太网', '10Gbps', 'SFP+', 'TCP/IP, RDMA', '数据库服务'],
                        ['万兆以太网', '10Gbps', 'SFP+ × 2', 'TCP/IP, RDMA, Bonding', '高可用数据库'],
                        ['25G以太网', '25Gbps', 'SFP28', 'TCP/IP, RDMA', '高性能计算'],
                        ['25G以太网', '25Gbps', 'SFP28 × 2', 'TCP/IP, RDMA, Bonding', '高可用HPC'],
                        ['40G以太网', '40Gbps', 'QSFP+', 'TCP/IP, RDMA', '大规模集群'],
                        ['100G以太网', '100Gbps', 'QSFP28', 'TCP/IP, RDMA', 'AI训练集群'],
                        ['100G以太网', '100Gbps', 'QSFP28 × 2', 'TCP/IP, RDMA, Bonding', '高可用AI集群'],
                        ['200G以太网', '200Gbps', 'QSFP56', 'TCP/IP, RDMA', '超大规模AI集群'],
                    ]
                },
                {
                    'title': '网络参数 - InfiniBand',
                    'type': 'table',
                    'headers': ['类型', '速率', '接口', '延迟', '适用场景'],
                    'data': [
                        ['InfiniBand SDR', '2.5Gbps', 'SFF-8470', '5μs', '传统HPC'],
                        ['InfiniBand DDR', '5Gbps', 'SFF-8470', '2.5μs', '传统HPC'],
                        ['InfiniBand QDR', '10Gbps', 'QSFP', '1.3μs', 'HPC集群'],
                        ['InfiniBand FDR', '14Gbps', 'QSFP', '0.7μs', '高性能HPC'],
                        ['InfiniBand EDR', '25Gbps', 'QSFP28', '0.5μs', 'AI训练集群'],
                        ['InfiniBand HDR', '200Gbps', 'QSFP56', '0.6μs', '大规模AI集群'],
                        ['InfiniBand HDR100', '100Gbps', 'QSFP56', '0.6μs', '中型AI集群'],
                        ['InfiniBand NDR', '400Gbps', 'QSFP112', '0.4μs', '下一代AI集群'],
                    ]
                },
                {
                    'title': 'GPU参数',
                    'type': 'table',
                    'headers': ['型号', '显存', 'CUDA核心', 'FP32性能', '适用场景'],
                    'data': [
                        ['NVIDIA T4', '16GB GDDR6', '2560', '8.1 TFLOPS', '推理、视频处理'],
                        ['NVIDIA A2', '16GB GDDR6', '1280', '4.5 TFLOPS', '边缘推理'],
                        ['NVIDIA A10', '24GB GDDR6', '6912', '31.2 TFLOPS', 'AI训练、推理'],
                        ['NVIDIA A10G', '24GB GDDR6', '6912', '31.2 TFLOPS', '云AI训练'],
                        ['NVIDIA A30', '24GB HBM2e', '6912', '19.5 TFLOPS', 'AI训练、推理'],
                        ['NVIDIA A100 40GB', '40GB HBM2e', '6912', '19.5 TFLOPS', 'AI训练'],
                        ['NVIDIA A100 80GB', '80GB HBM2e', '6912', '19.5 TFLOPS', '大规模AI训练'],
                        ['NVIDIA A800 40GB', '40GB HBM2e', '6912', '19.5 TFLOPS', 'AI训练（中国版）'],
                        ['NVIDIA A800 80GB', '80GB HBM2e', '6912', '19.5 TFLOPS', '大规模AI训练（中国版）'],
                        ['NVIDIA H100', '80GB HBM3', '16896', '60 TFLOPS', '下一代AI'],
                        ['NVIDIA H800', '80GB HBM3', '16896', '60 TFLOPS', '下一代AI（中国版）'],
                        ['AMD Instinct MI100', '32GB HBM2e', '7680', '11.5 TFLOPS', 'HPC'],
                        ['AMD Instinct MI200', '64GB HBM2e', '7680', '11.5 TFLOPS', 'HPC'],
                        ['AMD Instinct MI250X', '128GB HBM2e', '14080', '23.1 TFLOPS', '大规模HPC'],
                        ['Intel Ponte Vecchio', '128GB HBM2e', 'N/A', '45 TFLOPS', 'HPC'],
                    ]
                },
                {
                    'title': '电源参数',
                    'type': 'table',
                    'headers': ['功率', '效率', '冗余', 'PFC', '适用服务器'],
                    'data': [
                        ['500W', '80Plus Bronze', '无', '主动', '入门级'],
                        ['650W', '80Plus Bronze', '无', '主动', '入门级'],
                        ['800W', '80Plus Gold', '1+1', '主动', '标准级'],
                        ['1000W', '80Plus Gold', '1+1', '主动', '标准级'],
                        ['1200W', '80Plus Platinum', '1+1', '主动', '企业级'],
                        ['1600W', '80Plus Platinum', '1+1', '主动', '企业级'],
                        ['2000W', '80Plus Platinum', '2+1', '主动', '高性能计算'],
                        ['2400W', '80Plus Platinum', '2+1', '主动', '高性能计算'],
                        ['3000W', '80Plus Titanium', '3+1', '主动', '旗舰级'],
                        ['3600W', '80Plus Titanium', '3+1', '主动', '旗舰级'],
                    ]
                },
                {
                    'title': '散热参数',
                    'type': 'table',
                    'headers': ['类型', '散热能力', '噪音', 'PUE', '适用服务器'],
                    'data': [
                        ['风冷', '500W', '< 45dB', '1.5', '入门级'],
                        ['风冷', '800W', '< 50dB', '1.4', '标准级'],
                        ['风冷', '1200W', '< 55dB', '1.3', '企业级'],
                        ['风冷', '2000W', '< 60dB', '1.25', '高性能计算'],
                        ['液冷', '3000W', '< 45dB', '1.2', '高性能计算'],
                        ['液冷', '5000W', '< 50dB', '1.15', '旗舰级'],
                        ['液冷+风冷', '3000W', '< 50dB', '1.2', '高性能计算'],
                        ['液冷+风冷', '5000W', '< 55dB', '1.15', '旗舰级'],
                        ['浸没式液冷', '10000W', '< 40dB', '1.1', '超算中心'],
                        ['浸没式液冷', '20000W', '< 45dB', '1.05', '超算中心'],
                    ]
                },
                {
                    'title': '机箱参数',
                    'type': 'table',
                    'headers': ['规格', '尺寸（宽×深×高）', '硬盘位', '扩展槽', '适用场景'],
                    'data': [
                        ['1U', '430×600×44mm', '4×2.5寸', '2×PCIe', '入门级Web'],
                        ['1U', '430×650×44mm', '8×2.5寸', '2×PCIe', '标准级Web'],
                        ['2U', '430×600×88mm', '8×2.5寸+4×3.5寸', '6×PCIe', '企业级应用'],
                        ['2U', '430×750×88mm', '12×2.5寸+4×3.5寸', '6×PCIe', '企业级应用'],
                        ['2U', '430×800×88mm', '16×2.5寸+4×3.5寸', '8×PCIe', '高性能计算'],
                        ['4U', '430×700×176mm', '10×2.5寸+6×3.5寸', '8×PCIe', '高性能计算'],
                        ['4U', '430×800×176mm', '12×2.5寸+8×3.5寸', '10×PCIe', 'AI训练'],
                        ['4U', '430×900×176mm', '12×2.5寸+8×3.5寸', '10×PCIe', 'AI训练'],
                        ['6U', '430×900×264mm', '16×2.5寸+10×3.5寸', '12×PCIe', 'AI训练'],
                        ['6U', '430×1000×264mm', '24×2.5寸+12×3.5寸', '16×PCIe', '旗舰级AI'],
                    ]
                },
                {
                    'title': 'RAID控制器参数',
                    'type': 'table',
                    'headers': ['型号', '接口', '缓存', 'RAID级别', '适用场景'],
                    'data': [
                        ['LSI 9361-8i', 'SAS 12G', '1GB', '0/1/5/6/10/50/60', '企业级存储'],
                        ['LSI 9361-16i', 'SAS 12G', '2GB', '0/1/5/6/10/50/60', '企业级存储'],
                        ['LSI 9460-8i', 'SAS 12G', '2GB', '0/1/5/6/10/50/60', '高性能存储'],
                        ['LSI 9460-16i', 'SAS 12G', '4GB', '0/1/5/6/10/50/60', '高性能存储'],
                        ['LSI 9560-8i', 'PCIe 4.0', '4GB', '0/1/5/6/10/50/60', '极致性能'],
                        ['LSI 9560-16i', 'PCIe 4.0', '8GB', '0/1/5/6/10/50/60', '极致性能'],
                        ['Dell PERC H750', 'SAS 12G', '8GB', '0/1/5/6/10/50/60', 'Dell服务器'],
                        ['HP P408i-a', 'SAS 12G', '4GB', '0/1/5/6/10/50/60', 'HP服务器'],
                        ['HP P816i-a', 'SAS 12G', '8GB', '0/1/5/6/10/50/60', 'HP服务器'],
                        ['MegaRAID 9480-8i', 'PCIe 4.0', '8GB', '0/1/5/6/10/50/60', '极致性能'],
                    ]
                },
                {
                    'title': '远程管理卡参数',
                    'type': 'table',
                    'headers': ['型号', '接口', '协议', '功能', '适用服务器'],
                    'data': [
                        ['iDRAC9 Express', 'RJ45', 'IPMI 2.0', '远程控制、虚拟媒体', 'Dell入门级'],
                        ['iDRAC9 Enterprise', 'RJ45', 'IPMI 2.0, Redfish', '远程控制、虚拟媒体、监控', 'Dell企业级'],
                        ['iLO 5 Standard', 'RJ45', 'IPMI 2.0', '远程控制、虚拟媒体', 'HP入门级'],
                        ['iLO 5 Advanced', 'RJ45', 'IPMI 2.0, Redfish', '远程控制、虚拟媒体、监控', 'HP企业级'],
                        ['XCC Standard', 'RJ45', 'IPMI 2.0', '远程控制、虚拟媒体', '联想入门级'],
                        ['XCC Enterprise', 'RJ45', 'IPMI 2.0, Redfish', '远程控制、虚拟媒体、监控', '联想企业级'],
                        ['BMC Standard', 'RJ45', 'IPMI 2.0', '远程控制、虚拟媒体', '通用入门级'],
                        ['BMC Advanced', 'RJ45', 'IPMI 2.0, Redfish', '远程控制、虚拟媒体、监控', '通用企业级'],
                        ['OpenBMC', 'RJ45', 'IPMI 2.0, Redfish', '远程控制、虚拟媒体、监控', '开源方案'],
                        ['Supermicro BMC', 'RJ45', 'IPMI 2.0', '远程控制、虚拟媒体', '超微服务器'],
                    ]
                },
                {
                    'title': '环境要求',
                    'type': 'list',
                    'items': [
                        '工作温度：10°C - 35°C（标准级），5°C - 40°C（企业级）',
                        '存储温度：-40°C - 70°C',
                        '工作湿度：8% - 90%（非冷凝）',
                        '存储湿度：5% - 95%（非冷凝）',
                        '海拔高度：0 - 3000米（标准级），0 - 5000米（企业级）',
                        '电源电压：200-240V AC，50/60Hz',
                        '电源频率：47-63Hz',
                        '噪音水平：< 55dB（1米距离，标准级）',
                        '震动：0.5G（工作状态），1.5G（非工作状态）',
                        '冲击：10G（工作状态），30G（非工作状态）'
                    ]
                },
                {
                    'title': '认证标准',
                    'type': 'list',
                    'items': [
                        'CCC认证（中国强制性产品认证）',
                        'CE认证（欧盟安全认证）',
                        'FCC认证（美国联邦通信委员会）',
                        'RoHS认证（有害物质限制）',
                        'UL认证（美国安全实验室认证）',
                        'ISO 9001质量管理体系认证',
                        'ISO 14001环境管理体系认证',
                        'ISO 27001信息安全管理体系认证',
                        'ISO 45001职业健康安全管理体系认证',
                        '能源之星认证（Energy Star）'
                    ]
                },
                {
                    'title': '质保服务',
                    'type': 'table',
                    'headers': ['服务类型', '响应时间', '服务内容', '适用套餐'],
                    'data': [
                        ['基础质保', '24小时', '硬件故障更换', '入门级'],
                        ['标准质保', '8小时', '硬件故障更换+远程支持', '标准级'],
                        ['高级质保', '4小时', '硬件故障更换+远程支持+现场支持', '企业级'],
                        ['白金质保', '2小时', '硬件故障更换+远程支持+现场支持+备件先行', '旗舰级'],
                        ['定制质保', '协商', '根据客户需求定制服务内容', '定制级'],
                    ]
                },
            ]
        }
    
    def generate_spec_data_2(self):
        """生成参数文档数据2 - 网络服务参数（增强版，包含15个参数表）"""
        return {
            'title': 'CloudTech网络服务技术参数手册',
            'doc_no': 'SPEC-NET-2026-001',
            'version': 'V2.5',
            'date': datetime.now().strftime('%Y-%m-%d'),
            'description': '本文档详细说明了CloudTech服务器租聘服务提供的网络服务参数，包括带宽、延迟、丢包率、DDoS防护等关键网络指标，以及网络架构和服务等级协议（SLA）说明。',
            'sections': [
                {
                    'title': '带宽规格',
                    'type': 'table',
                    'headers': ['带宽类型', '速率', '计费方式', '峰值带宽', '适用场景'],
                    'data': [
                        ['共享带宽', '5Mbps', '固定月费', '标称带宽', '个人网站、博客'],
                        ['共享带宽', '10Mbps', '固定月费', '标称带宽', '小型网站'],
                        ['共享带宽', '20Mbps', '固定月费', '标称带宽', '中型网站'],
                        ['共享带宽', '50Mbps', '固定月费', '标称带宽', '大型网站'],
                        ['独享带宽', '10Mbps', '按带宽计费', '标称带宽', '企业网站、应用'],
                        ['独享带宽', '20Mbps', '按带宽计费', '标称带宽', '企业网站、应用'],
                        ['独享带宽', '50Mbps', '按带宽计费', '标称带宽', '企业网站、应用'],
                        ['独享带宽', '100Mbps', '按带宽计费', '标称带宽', '企业网站、应用'],
                        ['独享带宽', '200Mbps', '按带宽计费', '标称带宽', '大型应用'],
                        ['独享带宽', '500Mbps', '按带宽计费', '标称带宽', '大型应用'],
                        ['BGP多线', '10Mbps', '按带宽计费', '标称带宽', '全国访问加速'],
                        ['BGP多线', '50Mbps', '按带宽计费', '标称带宽', '全国访问加速'],
                        ['BGP多线', '100Mbps', '按带宽计费', '标称带宽', '全国访问加速'],
                        ['BGP多线', '500Mbps', '按带宽计费', '标称带宽', '全国访问加速'],
                        ['BGP多线', '1000Mbps', '按带宽计费', '标称带宽', '全国访问加速'],
                        ['专线接入', '100Mbps', '按带宽计费', '标称带宽', '企业互联'],
                        ['专线接入', '200Mbps', '按带宽计费', '标称带宽', '企业互联'],
                        ['专线接入', '500Mbps', '按带宽计费', '标称带宽', '企业互联'],
                        ['专线接入', '1000Mbps', '按带宽计费', '标称带宽', '企业互联'],
                        ['专线接入', '10000Mbps', '按带宽计费', '标称带宽', '企业互联'],
                    ]
                },
                {
                    'title': '网络性能指标',
                    'type': 'table',
                    'headers': ['指标', '国内', '国际', '说明'],
                    'data': [
                        ['网络延迟', '< 20ms', '< 100ms', '平均往返延迟'],
                        ['网络延迟（峰值）', '< 50ms', '< 200ms', '峰值往返延迟'],
                        ['丢包率', '< 0.01%', '< 0.1%', '正常负载下'],
                        ['丢包率（峰值）', '< 0.1%', '< 1%', '峰值负载下'],
                        ['抖动', '< 5ms', '< 20ms', '延迟变化'],
                        ['抖动（峰值）', '< 10ms', '< 50ms', '峰值延迟变化'],
                        ['可用性', '99.9%', '99.5%', '月度SLA'],
                        ['可用性（峰值）', '99.5%', '99.0%', '峰值月度SLA'],
                        ['故障恢复', '< 30分钟', '< 60分钟', '平均恢复时间'],
                        ['故障恢复（紧急）', '< 15分钟', '< 30分钟', '紧急恢复时间'],
                    ]
                },
                {
                    'title': 'DDoS防护参数',
                    'type': 'table',
                    'headers': ['防护等级', '防护能力', '清洗节点', '响应时间', '适用套餐'],
                    'data': [
                        ['基础版', '10Gbps', '3个', '自动', '入门级'],
                        ['标准版', '20Gbps', '5个', '自动', '标准级'],
                        ['标准版', '50Gbps', '5个', '< 5分钟', '标准级'],
                        ['高级版', '100Gbps', '10个', '< 2分钟', '企业级'],
                        ['高级版', '200Gbps', '10个', '< 2分钟', '企业级'],
                        ['旗舰版', '300Gbps', '15个', '< 1分钟', '旗舰级'],
                        ['旗舰版', '500Gbps', '20个', '实时', '旗舰级'],
                        ['定制版', '1000Gbps', '30个', '实时', '定制级'],
                        ['定制版', '2000Gbps', '50个', '实时', '定制级'],
                        ['定制版', '5000Gbps', '100个', '实时', '定制级'],
                    ]
                },
                {
                    'title': 'IP地址分配',
                    'type': 'table',
                    'headers': ['IP类型', '数量', '费用', '说明'],
                    'data': [
                        ['IPv4公网', '1个', '免费', '默认分配'],
                        ['IPv4公网', '2个', '¥100/个/月', '需申请'],
                        ['IPv4公网', '3-5个', '¥100/个/月', '需申请'],
                        ['IPv4公网', '6-10个', '¥80/个/月', '需申请'],
                        ['IPv4公网', '11-20个', '¥60/个/月', '需申请'],
                        ['IPv4公网', '21-50个', '¥50/个/月', '需申请'],
                        ['IPv4公网', '51-100个', '¥40/个/月', '需申请'],
                        ['IPv6公网', '/64', '免费', '默认分配'],
                        ['IPv6公网', '/56', '免费', '需申请'],
                        ['IPv6公网', '/48', '¥200/月', '需申请'],
                    ]
                },
                {
                    'title': 'CDN加速参数',
                    'type': 'table',
                    'headers': ['节点类型', '节点数量', '覆盖范围', '加速效果'],
                    'data': [
                        ['国内节点', '500+', '全国31省', '延迟降低50%'],
                        ['国内节点（边缘）', '2000+', '地市级覆盖', '就近访问'],
                        ['海外节点（亚太）', '50+', '10+国家', '亚太访问加速'],
                        ['海外节点（欧美）', '50+', '20+国家', '欧美访问加速'],
                        ['海外节点（全球）', '100+', '50+国家', '国际访问加速'],
                        ['边缘节点', '2000+', '地市级覆盖', '就近访问'],
                        ['边缘节点（国内）', '1500+', '全国地市级', '国内就近访问'],
                        ['边缘节点（海外）', '500+', '全球主要城市', '海外就近访问'],
                        ['全站加速节点', '3000+', '全球', '全站加速'],
                        ['直播加速节点', '500+', '全球', '直播加速'],
                    ]
                },
                {
                    'title': '负载均衡参数',
                    'type': 'table',
                    'headers': ['类型', '监听端口', '后端服务器', '健康检查', '算法'],
                    'data': [
                        ['四层负载', '1-65535', '1-1000台', 'TCP/UDP', '轮询/加权'],
                        ['四层负载（高性能）', '1-65535', '1-5000台', 'TCP/UDP', '轮询/加权/最小连接'],
                        ['七层负载', '80/443', '1-500台', 'HTTP/HTTPS', '轮询/IP哈希'],
                        ['七层负载（高性能）', '80/443/8080', '1-2000台', 'HTTP/HTTPS', '轮询/IP哈希/URL哈希'],
                        ['全局负载', 'DNS', '多地域', 'HTTP', '地理位置'],
                        ['全局负载（高级）', 'DNS', '全球多地域', 'HTTP/HTTPS', '地理位置/延迟'],
                        ['内网负载', '1-65535', '1-1000台', 'TCP/UDP/HTTP', '轮询/加权'],
                        ['跨地域负载', '1-65535', '多地域', 'TCP/UDP/HTTP', '轮询/加权/地理位置'],
                        ['混合负载', '1-65535', '混合云', 'TCP/UDP/HTTP', '轮询/加权'],
                        ['容器负载', '1-65535', 'K8s Pod', 'TCP/HTTP', '轮询/加权'],
                    ]
                },
                {
                    'title': 'VPN参数',
                    'type': 'table',
                    'headers': ['类型', '协议', '带宽', '加密', '适用场景'],
                    'data': [
                        ['IPsec VPN', 'IPsec', '100Mbps', 'AES-256', '站点互联'],
                        ['IPsec VPN', 'IPsec', '500Mbps', 'AES-256', '站点互联'],
                        ['IPsec VPN', 'IPsec', '1000Mbps', 'AES-256', '站点互联'],
                        ['SSL VPN', 'SSL/TLS', '50Mbps', 'AES-256', '远程接入'],
                        ['SSL VPN', 'SSL/TLS', '100Mbps', 'AES-256', '远程接入'],
                        ['SSL VPN', 'SSL/TLS', '200Mbps', 'AES-256', '远程接入'],
                        ['GRE隧道', 'GRE', '100Mbps', '无', '网络互联'],
                        ['GRE隧道', 'GRE', '500Mbps', '无', '网络互联'],
                        ['VXLAN', 'VXLAN', '10Gbps', '无', '大二层网络'],
                        ['WireGuard', 'WireGuard', '500Mbps', 'ChaCha20', '现代VPN'],
                    ]
                },
                {
                    'title': '防火墙参数',
                    'type': 'table',
                    'headers': ['类型', '吞吐量', '并发连接', '规则数', '适用场景'],
                    'data': [
                        ['基础防火墙', '1Gbps', '10万', '100条', '入门级'],
                        ['标准防火墙', '5Gbps', '50万', '500条', '标准级'],
                        ['高级防火墙', '10Gbps', '100万', '2000条', '企业级'],
                        ['下一代防火墙', '20Gbps', '200万', '5000条', '企业级'],
                        ['下一代防火墙', '40Gbps', '500万', '10000条', '旗舰级'],
                        ['Web应用防火墙', '1Gbps', '10万', '100条', 'Web应用'],
                        ['Web应用防火墙', '5Gbps', '50万', '500条', 'Web应用'],
                        ['Web应用防火墙', '10Gbps', '100万', '2000条', 'Web应用'],
                        ['云防火墙', '10Gbps', '100万', '2000条', '云环境'],
                        ['云防火墙', '40Gbps', '500万', '10000条', '云环境'],
                    ]
                },
                {
                    'title': 'DNS参数',
                    'type': 'table',
                    'headers': ['类型', '解析速度', 'QPS', '记录数', '适用场景'],
                    'data': [
                        ['基础DNS', '< 50ms', '1000', '100条', '个人网站'],
                        ['标准DNS', '< 30ms', '5000', '500条', '企业网站'],
                        ['高级DNS', '< 20ms', '20000', '2000条', '大型网站'],
                        ['企业DNS', '< 10ms', '100000', '10000条', '企业应用'],
                        ['智能DNS', '< 10ms', '100000', '10000条', '多地域部署'],
                        ['全球DNS', '< 50ms', '500000', '50000条', '全球应用'],
                        ['私有DNS', '< 10ms', '10000', '5000条', '内网解析'],
                        ['反向DNS', '< 30ms', '5000', '1000条', '反向解析'],
                        ['DNSSEC', '< 50ms', '10000', '5000条', '安全解析'],
                        ['Anycast DNS', '< 20ms', '1000000', '100000条', '高可用解析'],
                    ]
                },
                {
                    'title': 'SSL证书参数',
                    'type': 'table',
                    'headers': ['类型', '验证方式', '有效期', '保护域名', '费用'],
                    'data': [
                        ['DV证书', '域名验证', '1年', '1个域名', '免费'],
                        ['DV证书', '域名验证', '1年', '通配符', '¥500/年'],
                        ['OV证书', '组织验证', '1年', '1个域名', '¥2000/年'],
                        ['OV证书', '组织验证', '1年', '通配符', '¥5000/年'],
                        ['OV证书', '组织验证', '2年', '通配符', '¥8000/2年'],
                        ['EV证书', '扩展验证', '1年', '1个域名', '¥5000/年'],
                        ['EV证书', '扩展验证', '2年', '1个域名', '¥8000/2年'],
                        ['多域名证书', '域名验证', '1年', '5个域名', '¥1500/年'],
                        ['多域名证书', '组织验证', '1年', '10个域名', '¥5000/年'],
                        ['代码签名证书', '组织验证', '1年', '代码签名', '¥3000/年'],
                    ]
                },
                {
                    'title': '监控参数',
                    'type': 'table',
                    'headers': ['类型', '监控项', '采样频率', '保留时间', '告警方式'],
                    'data': [
                        ['基础监控', 'CPU/内存/磁盘', '1分钟', '7天', '邮件'],
                        ['标准监控', 'CPU/内存/磁盘/网络', '30秒', '30天', '邮件/短信'],
                        ['高级监控', '全栈监控', '15秒', '90天', '邮件/短信/电话'],
                        ['企业监控', '全栈监控+日志', '10秒', '180天', '邮件/短信/电话/Webhook'],
                        ['实时监控', '全栈监控+日志+链路', '5秒', '365天', '全渠道告警'],
                        ['网络监控', '流量/延迟/丢包', '30秒', '30天', '邮件/短信'],
                        ['应用监控', 'APM全链路', '10秒', '90天', '邮件/短信'],
                        ['日志监控', '日志分析', '实时', '30天', '邮件/短信'],
                        ['安全监控', '入侵检测', '实时', '90天', '邮件/短信/电话'],
                        ['业务监控', '业务指标', '1分钟', '365天', '邮件/短信/电话'],
                    ]
                },
                {
                    'title': '网络架构说明',
                    'type': 'text',
                    'content': 'CloudTech网络架构采用多层次冗余设计，包括：核心层（双核心交换机）、汇聚层（双汇聚交换机）、接入层（双上行链路）。全网支持BGP多线接入，覆盖电信、联通、移动、教育网等主流运营商。网络设备采用Cisco、华为等一线品牌，支持SDN软件定义网络，实现灵活的网络配置和管理。网络架构支持IPv4/IPv6双栈，支持VXLAN大二层网络，支持SD-WAN智能广域网。'
                },
                {
                    'title': 'SLA服务等级协议',
                    'type': 'list',
                    'items': [
                        '网络可用性：月度可用性≥99.9%，否则按故障时长赔偿',
                        '网络延迟：国内平均延迟<20ms，国际<100ms',
                        '丢包率：正常负载下<0.01%',
                        '故障响应：7×24小时监控，故障响应时间<15分钟',
                        '赔偿标准：每超出SLA承诺1小时，赔偿月费用的5%',
                        '最高赔偿：不超过月费用的100%',
                        '数据持久性：99.999999999%（11个9）',
                        '数据可恢复性：99.999999999%（11个9）',
                        '服务支持：7×24小时技术支持',
                        '升级保障：支持在线升级，无需停机'
                    ]
                },
                {
                    'title': '网络安全措施',
                    'type': 'list',
                    'items': [
                        '防火墙：支持自定义安全组规则，精细化访问控制',
                        '入侵检测：实时监控异常流量和攻击行为',
                        '流量清洗：DDoS攻击自动清洗，保障业务连续性',
                        'Web应用防火墙（WAF）：防护SQL注入、XSS等攻击',
                        'SSL证书：支持免费SSL证书和付费高级证书',
                        '安全审计：完整的网络访问日志和审计记录',
                        '漏洞扫描：定期安全扫描和漏洞修复',
                        '安全加固：操作系统和应用安全加固',
                        '数据加密：传输加密和存储加密',
                        '访问控制：基于角色的访问控制（RBAC）'
                    ]
                },
                {
                    'title': '网络拓扑',
                    'type': 'table',
                    'headers': ['层级', '设备', '数量', '带宽', '说明'],
                    'data': [
                        ['核心层', '核心交换机', '2台', '100Gbps', '双核心冗余'],
                        ['核心层', '路由器', '2台', '100Gbps', '双路由冗余'],
                        ['汇聚层', '汇聚交换机', '4台', '40Gbps', '双汇聚冗余'],
                        ['汇聚层', '负载均衡器', '4台', '40Gbps', '双负载均衡冗余'],
                        ['接入层', '接入交换机', '20台', '10Gbps', '双上行链路'],
                        ['接入层', '服务器', '1000台', '10Gbps', '双网卡绑定'],
                        ['出口层', '边界路由器', '2台', '100Gbps', '双出口冗余'],
                        ['出口层', '防火墙', '2台', '40Gbps', '双防火墙冗余'],
                        ['安全层', 'DDoS清洗设备', '4台', '100Gbps', '分布式清洗'],
                        ['安全层', 'WAF设备', '4台', '10Gbps', '应用层防护'],
                    ]
                },
            ]
        }
    
    def generate_all_documents(self):
        """生成所有测试文档"""
        print("=" * 60)
        print("开始生成测试数据集（增强版）...")
        print("=" * 60)
        
        print("\n[1/9] 生成PDF报价单...")
        self.create_pdf_quotation(
            os.path.join(self.output_dir, "报价单_企业级服务器方案.pdf"),
            self.generate_quotation_data_1()
        )
        self.create_pdf_quotation(
            os.path.join(self.output_dir, "报价单_中小企业入门方案.pdf"),
            self.generate_quotation_data_2()
        )
        
        print("\n[2/9] 生成Word报价单...")
        self.create_word_quotation(
            os.path.join(self.output_dir, "报价单_企业级服务器方案.docx"),
            self.generate_quotation_data_1()
        )
        self.create_word_quotation(
            os.path.join(self.output_dir, "报价单_中小企业入门方案.docx"),
            self.generate_quotation_data_2()
        )
        
        print("\n[3/9] 生成Excel报价单...")
        self.create_excel_quotation(
            os.path.join(self.output_dir, "报价单_企业级服务器方案.xlsx"),
            self.generate_quotation_data_1()
        )
        self.create_excel_quotation(
            os.path.join(self.output_dir, "报价单_中小企业入门方案.xlsx"),
            self.generate_quotation_data_2()
        )
        
        print("\n[4/9] 生成PDF产品文档...")
        self.create_pdf_product_doc(
            os.path.join(self.output_dir, "产品手册_高性能计算服务器.pdf"),
            self.generate_product_data_1()
        )
        self.create_pdf_product_doc(
            os.path.join(self.output_dir, "产品手册_云服务器产品.pdf"),
            self.generate_product_data_2()
        )
        
        print("\n[5/9] 生成Word产品文档...")
        self.create_word_product_doc(
            os.path.join(self.output_dir, "产品手册_高性能计算服务器.docx"),
            self.generate_product_data_1()
        )
        self.create_word_product_doc(
            os.path.join(self.output_dir, "产品手册_云服务器产品.docx"),
            self.generate_product_data_2()
        )
        
        print("\n[6/9] 生成PDF参数文档...")
        self.create_pdf_spec_doc(
            os.path.join(self.output_dir, "技术参数_服务器硬件参数.pdf"),
            self.generate_spec_data_1()
        )
        self.create_pdf_spec_doc(
            os.path.join(self.output_dir, "技术参数_网络服务参数.pdf"),
            self.generate_spec_data_2()
        )
        
        print("\n[7/9] 生成Word参数文档...")
        self.create_word_spec_doc(
            os.path.join(self.output_dir, "技术参数_服务器硬件参数.docx"),
            self.generate_spec_data_1()
        )
        self.create_word_spec_doc(
            os.path.join(self.output_dir, "技术参数_网络服务参数.docx"),
            self.generate_spec_data_2()
        )
        
        print("\n[8/9] 生成Excel参数文档...")
        self.create_excel_spec_doc(
            os.path.join(self.output_dir, "技术参数_服务器硬件参数.xlsx"),
            self.generate_spec_data_1()
        )
        self.create_excel_spec_doc(
            os.path.join(self.output_dir, "技术参数_网络服务参数.xlsx"),
            self.generate_spec_data_2()
        )
        
        print("\n[9/9] 统计文件信息...")
        print("\n" + "=" * 60)
        print("✓ 所有测试文档生成完成！")
        print(f"✓ 输出目录: {os.path.abspath(self.output_dir)}")
        print("=" * 60)
        
        print("\n生成的文件列表：")
        for filename in sorted(os.listdir(self.output_dir)):
            filepath = os.path.join(self.output_dir, filename)
            size = os.path.getsize(filepath)
            print(f"  - {filename} ({size:,} bytes)")


if __name__ == "__main__":
    generator = TestDataGenerator(output_dir="output")
    generator.generate_all_documents()
