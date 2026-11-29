terraform {
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }
}

provider "aws" {
  region = "us-east-1"
}

# Deployment configuration
variable "project_name" {
  default = "driveease"
}

variable "instance_type" {
  default = "t3.medium"
}

variable "ami_id" {
  default = "ami-0a951420c495183dc"
}

variable "vpc_id" {
  default = "vpc-07431dd22131c920b"
}

variable "subnet_id" {
  default = "subnet-000fc7f055f409471"
}

# Security group
resource "aws_security_group" "driveease_sg" {
  name        = "${var.project_name}-sg"
  description = "Security group for DriveEase backend"
  vpc_id      = var.vpc_id

  # Public API Gateway
  ingress {
    description = "API Gateway"
    from_port   = 8090
    to_port     = 8090
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  # SSH - restrict to your public IP later
  ingress {
    description = "SSH access"
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name = "${var.project_name}-sg"
  }
}

# EC2 instance
resource "aws_instance" "driveease_server" {
  ami                    = var.ami_id
  instance_type          = var.instance_type
  subnet_id              = var.subnet_id
  vpc_security_group_ids = [aws_security_group.driveease_sg.id]
  key_name               = "driveease-key"

  associate_public_ip_address = true

  root_block_device {
    volume_size = 30
    volume_type = "gp3"
  }

  user_data = <<-EOF
              #!/bin/bash
              apt-get update -y
              apt-get install -y docker.io docker-compose-v2 git
              systemctl enable docker
              systemctl start docker
              usermod -aG docker ubuntu
              EOF

  tags = {
    Name = "DriveEase-Backend-Server"
  }
}

# Outputs
output "instance_public_ip" {
  value = aws_instance.driveease_server.public_ip
}

output "api_base_url" {
  value = "http://${aws_instance.driveease_server.public_ip}:8090"
}